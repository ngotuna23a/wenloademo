import assert from 'node:assert/strict';
import fs from 'node:fs/promises';
import path from 'node:path';
import {spawnSync} from 'node:child_process';
import {randomUUID} from 'node:crypto';

const base = (process.argv.slice(2).find(argument => !argument.startsWith('--'))
    || 'http://127.0.0.1:18081/Webbanloa').replace(/\/$/, '');
if (base !== 'http://127.0.0.1:18081/Webbanloa') throw new Error('Use the isolated shop on port 18081');
const output = path.resolve('build/fulfillment-ui');
const version = await fetch('http://127.0.0.1:19222/json/version').then(response => response.json());
const socket = new WebSocket(version.webSocketDebuggerUrl);
await new Promise((resolve, reject) => {
    socket.addEventListener('open', resolve, { once: true });
    socket.addEventListener('error', reject, { once: true });
});
let sequence = 0;
const pending = new Map();
const contexts = [];
const pageContexts = new Map();
const loads = new Map();
socket.addEventListener('message', event => {
    const message = JSON.parse(event.data);
    if (message.method === 'Page.loadEventFired') loads.set(message.sessionId, (loads.get(message.sessionId) || 0) + 1);
    const request = pending.get(message.id);
    if (!request) return;
    pending.delete(message.id);
    clearTimeout(request.timeout);
    if (message.error) request.reject(new Error(message.error.message));
    else request.resolve(message.result);
});
function send(method, params = {}, sessionId) {
    return new Promise((resolve, reject) => {
        const id = ++sequence;
        const timeout = setTimeout(() => { pending.delete(id); reject(new Error('CDP timeout ' + method)); }, 20000);
        pending.set(id, { resolve, reject, timeout });
        socket.send(JSON.stringify({ id, method, params, ...(sessionId ? { sessionId } : {}) }));
    });
}
async function page(existingContext) {
    const browserContextId = existingContext || (await send('Target.createBrowserContext')).browserContextId;
    if (!existingContext) contexts.push(browserContextId);
    const { targetId } = await send('Target.createTarget', { url: 'about:blank', browserContextId });
    const { sessionId } = await send('Target.attachToTarget', { targetId, flatten: true });
    await send('Page.enable', {}, sessionId);
    await send('Runtime.enable', {}, sessionId);
    pageContexts.set(sessionId, browserContextId);
    return sessionId;
}
async function evaluate(session, expression) {
    const result = await send('Runtime.evaluate', { expression, awaitPromise: true, returnByValue: true }, session);
    if (result.exceptionDetails) throw new Error(result.exceptionDetails.exception?.description || result.exceptionDetails.text);
    return result.result.value;
}
async function until(session, expression) {
    const deadline = Date.now() + 18000;
    while (Date.now() < deadline) {
        if (await evaluate(session, expression)) return;
        await new Promise(resolve => setTimeout(resolve, 100));
    }
    throw new Error('Condition timed out ' + expression);
}
async function navigate(session, route) {
    const before = loads.get(session) || 0;
    await send('Page.navigate', { url: base + route }, session);
    const deadline = Date.now() + 18000;
    while ((loads.get(session) || 0) === before && Date.now() < deadline) await new Promise(resolve => setTimeout(resolve, 100));
    assert.ok((loads.get(session) || 0) > before);
    await until(session, 'document.readyState === "complete"');
}
async function viewport(session, width, height = 900) {
    await send('Emulation.setDeviceMetricsOverride', { width, height, deviceScaleFactor: 1, mobile: width < 768 }, session);
}
async function shot(session, name) {
    await fs.mkdir(output, { recursive: true });
    await evaluate(session, 'Promise.all(Array.from(document.images).map(image => { image.loading = "eager"; return image.decode().catch(() => {}); }))');
    await evaluate(session, `Promise.all(Array.from(document.querySelectorAll('[data-hero-slide]:not([hidden])'))
        .flatMap(slide => slide.getAnimations().map(animation => animation.finished.catch(() => {}))))`);
    const data = await send('Page.captureScreenshot' , { format: 'png', captureBeyondViewport: true }, session);
    await fs.writeFile(path.join(output, name + '.png'), Buffer.from(data.data, 'base64'));
}
function sql(query) {
    const result = spawnSync('C:\\xampp\\mysql\\bin\\mysql.exe', ['--no-defaults', '--protocol=TCP', '--host=127.0.0.1',
        '--port=13316', '--user=root', '--batch', '--skip-column-names', '--default-character-set=utf8mb4',
        'webloa_redesign_verify', '-e', query], {encoding:'utf8'});
    assert.equal(result.status, 0, 'Disposable fixture query failed');
    return result.stdout.trim();
}
const click = (session, selector) => evaluate(session, `document.querySelector(${JSON.stringify(selector)}).click()`);
async function login(session, admin = false) {
    await navigate(session, '/login');
    await evaluate(session, `document.querySelector('[name=username]').value=${JSON.stringify(admin ? 'managerdemo' : 'customerdemo')};
        document.querySelector('[name=password]').value=${JSON.stringify(admin ? 'manager123' : 'customer123')}`);
    await click(session, '.login-form button[type=submit]');
    await until(session, `!location.pathname.endsWith('/login') && document.readyState === 'complete'`);
}
async function fits(session, width, selector = 'main button, main .button, .order-reset, .payment-choice') {
    assert.ok(await evaluate(session, 'document.documentElement.scrollWidth <= innerWidth + 1'), 'Overflow at ' + width);
    assert.ok(await evaluate(session, `Array.from(document.querySelectorAll(${JSON.stringify(selector)})).filter(control=>
        control.getClientRects().length && getComputedStyle(control).visibility!=='hidden').every(control=>{
            const box=control.getBoundingClientRect(); return box.height>=44 && box.width>=44 && box.left>=-1 && box.right<=innerWidth+1;
        })`), 'Control target/clipping at ' + width);
}
let fixture;
let approvedFixture;
try {
    const owner = Number(sql("SELECT id FROM accounts WHERE username='customerdemo' AND role='CUSTOMER'"));
    assert.ok(owner > 0);
    const key = randomUUID();
    sql(`INSERT INTO orders(customer_id,request_key,recipient,phone,address,status,total,payment_method,payment_status)
        VALUES(${owner},'${key}','Browser Fixture','0912345678','Test address','SHIPPING',1000,'COD','UNPAID')`);
    fixture = Number(sql(`SELECT id FROM orders WHERE customer_id=${owner} AND request_key='${key}'`));
    const customer = await page();
    const manager = await page();
    await login(customer);
    await login(manager, true);
    const today = sql('SELECT DATE(CURRENT_TIMESTAMP)');
    for (const width of [360, 390, 768, 1280]) {
        for (const [session, route] of [[customer, '/orders'], [manager, '/admin/orders']]) {
            await viewport(session, width);
            await navigate(session, route);
            await fits(session, width);
            assert.ok(await evaluate(session, `Array.from(document.querySelectorAll('.order-filters input[type=date]')).every(input=>
                input.min==='2026-01-01' && input.max===${JSON.stringify(today)})`));
            assert.ok(await evaluate(session, `document.querySelector('[data-filter-submit]').hidden
                || getComputedStyle(document.querySelector('[data-filter-submit]')).display==='none'`), 'Manual filter still visible');
            await evaluate(session, `(()=>{const select=document.querySelector('.order-filters [name=status]'); select.value='SHIPPING'; select.dispatchEvent(new Event('change',{bubbles:true}))})()`);
            await until(session, `new URLSearchParams(location.search).get('status')==='SHIPPING' && document.readyState==='complete'`);
            assert.ok(await evaluate(session, `Array.from(document.querySelectorAll('.order-list-row [data-status]')).every(badge=>badge.dataset.status==='SHIPPING')`));
            await click(session, '.order-reset');
            await until(session, 'location.search==="" && document.readyState==="complete"');
            if (width===390 || width===1280) await shot(session, (session===manager?'manager':'customer')+'-orders-'+width);
        }
        console.log('PASS orders automatic filtering date bounds targets and layout ' + width);
    }
    await navigate(customer, '/orders?id=' + fixture);
    await click(customer, 'button[name=action][value=receive]');
    await until(customer, `document.querySelector('.order-meta [data-status="COMPLETED"]') && document.querySelector('.return-request')`);
    for (const width of [360, 390, 768, 1280]) {
        await viewport(customer, width);
        await fits(customer, width);
        if (width===390) await shot(customer, 'customer-return-request-'+width);
    }
    await evaluate(customer, `document.querySelector('[name=reason]').value='Browser fixture product condition needs review'`);
    await click(customer, '.return-request button');
    await until(customer, `document.querySelector('.return-message')?.textContent.includes('Browser fixture') && !document.querySelector('.return-request')`);
    await navigate(manager, '/admin/orders?id=' + fixture);
    for (const width of [360, 390, 768, 1280]) {
        await viewport(manager, width);
        await fits(manager, width);
        if (width===390 || width===1280) await shot(manager, 'manager-return-review-'+width);
    }
    await evaluate(manager, `document.querySelector('.return-review [name=response]').value='Browser fixture reply: please supply matching item details'`);
    await click(manager, '.return-review button[value=reject]');
    await until(manager, `!document.querySelector('.return-review') && document.body.textContent.includes('Browser fixture reply')`);
    await navigate(customer, '/orders?id=' + fixture);
    assert.ok(await evaluate(customer, `document.body.textContent.includes('Browser fixture reply')`));
    assert.ok(await evaluate(customer, `document.querySelector('.order-meta [data-status="COMPLETED"]') && document.querySelector('.order-return-note [data-return="REJECTED"]')`));
    const refundKey = randomUUID();
    sql(`INSERT INTO orders(customer_id,request_key,recipient,phone,address,status,total,payment_method,payment_status,received_at)
        VALUES(${owner},'${refundKey}','Refund Fixture','0912345678','Test address','COMPLETED',1000,'COD','PAID',CURRENT_TIMESTAMP)`);
    approvedFixture = Number(sql(`SELECT id FROM orders WHERE customer_id=${owner} AND request_key='${refundKey}'`));
    sql(`INSERT INTO order_items(order_id,product_id,product_name,unit_price,quantity) VALUES(${approvedFixture},1,'Return and refund fixture',1000,1)`);
    await navigate(customer, '/orders?id=' + approvedFixture);
    await evaluate(customer, `document.querySelector('[name=reason]').value='Refund fixture: damaged speaker'`);
    await click(customer, '.return-request button');
    await until(customer, `document.querySelector('.return-message')`);
    await navigate(manager, '/admin/dashboard');
    const beforeRefund = await evaluate(manager, `Number(document.querySelector('[data-metric=revenue]').dataset.value)`);
    const pendingBefore = await evaluate(manager, `Number(document.querySelector('[data-metric=pending]').dataset.value)`);
    await click(manager, '[data-metric=pending]');
    await until(manager, `location.search.includes('PENDING') && document.querySelector('a.order-list-row[href*="?id=${approvedFixture}&"]')`);
    await click(manager, `a.order-list-row[href*="?id=${approvedFixture}&"]`);
    await until(manager, `document.querySelector('.return-review')`);
    await evaluate(manager, `document.querySelector('.return-review [name=response]').value='Full return and refund confirmed'`);
    await click(manager, '.return-review button[value=approve]');
    await until(manager, `document.querySelector('.order-meta [data-status="RETURNED"]') && document.querySelector('[data-payment="REFUNDED"]')`);
    for (const width of [360,390,768,1280]) {
        await viewport(manager, width); await fits(manager, width);
        if (width===390 || width===1280) await shot(manager, 'manager-refunded-'+width);
    }
    await navigate(manager, '/admin/dashboard');
    assert.equal(await evaluate(manager, `Number(document.querySelector('[data-metric=revenue]').dataset.value)`), beforeRefund-1000);
    assert.equal(await evaluate(manager, `Number(document.querySelector('[data-metric=pending]').dataset.value)`), pendingBefore);
    await navigate(customer, '/orders?status=RETURNED');
    assert.ok(await evaluate(customer, `document.querySelector('a.order-list-row[href*="?id=${approvedFixture}&"] [data-status="RETURNED"]')`));
    await navigate(customer, '/orders?id=' + approvedFixture);
    assert.ok(await evaluate(customer, `document.querySelector('.order-meta [data-status="RETURNED"]') && document.querySelector('[data-payment="REFUNDED"]') && !document.querySelector('.return-request')`));
    console.log('PASS pending dashboard discovers returns approval updates revenue and refunded order rejection keeps completed badge');
    console.log('PASS receive and return request/review use normal forms with visible customer reply');
    await navigate(customer, '/products?id=1');
    await click(customer, 'button[value=buy]');
    await until(customer, `location.pathname.endsWith('/checkout') && document.querySelector('.payment-options')`);
    for (const width of [360, 390, 768, 1280]) {
        await viewport(customer, width);
        await fits(customer, width);
        assert.ok(await evaluate(customer, `document.querySelector('.checkout-estimate').textContent.trim().length>20`));
        await click(customer, '.payment-choice:has([value=BANK_TRANSFER])');
        assert.ok(await evaluate(customer, `document.querySelector('[value=BANK_TRANSFER]').checked && !document.querySelector('[data-bank-instructions]').hidden`));
        await fits(customer, width);
        if (width===390 || width===1280) await shot(customer, 'checkout-bank-'+width);
        await click(customer, '.payment-choice:has([value=COD])');
        assert.ok(await evaluate(customer, `document.querySelector('[value=COD]').checked && document.querySelector('[data-bank-instructions]').hidden`));
    }
    console.log('PASS checkout COD/bank selection instructions ETA and responsive targets');
    await navigate(customer, '/products?action=cart');
    assert.equal(await evaluate(customer, `document.querySelector('main > .breadcrumb')`), null);
    console.log('FULFILLMENT_BROWSER_SMOKE_PASS');
} finally {
    try {
        for (const order of [approvedFixture, fixture].filter(Boolean)) {
            sql('DELETE FROM order_items WHERE order_id=' + order);
            sql('DELETE FROM order_returns WHERE order_id=' + order);
            sql('DELETE FROM orders WHERE id=' + order);
        }
    } finally {
        for (const browserContextId of contexts) await send('Target.disposeBrowserContext', {browserContextId});
        socket.close();
    }
}
