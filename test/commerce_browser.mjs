import {pbkdf2Sync, randomBytes} from 'node:crypto';
import assert from 'node:assert/strict';
import fs from 'node:fs/promises';
import path from 'node:path';
import {spawnSync} from 'node:child_process';
import {randomUUID} from 'node:crypto';

const base = (process.argv.slice(2).find(argument => !argument.startsWith('--'))
    || 'http://127.0.0.1:18081/Webbanloa').replace(/\/$/, '');
if (base !== 'http://127.0.0.1:18081/Webbanloa') throw new Error('Use the isolated shop on port 18081');
const output = path.resolve('build/commerce-ui');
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

let conversation;
let owner;
try {
    const manager = await page(); await login(manager, true);
    await navigate(manager, '/admin/chat');
    const buyer = await page(); await navigate(buyer, '/products?id=1');
    for (const width of [360, 390, 768, 1280, 1920]) {
        await viewport(buyer, width);
        await fits(buyer, width, '.buy-buttons button');
        assert.ok(await evaluate(buyer, `!document.querySelector('.detail-copy .detail-specs')
            && document.querySelector('.detail-specs-full').getBoundingClientRect().width >= document.querySelector('.detail-grid').getBoundingClientRect().width - 2`));
        if ([390, 1280].includes(width)) await shot(buyer, 'detail-' + width);
    }
    await click(buyer, '.support-launch');
    await evaluate(buyer, 'document.querySelector(".support-compose textarea").value="New live inbox conversation"');
    await click(buyer, '.support-compose button');
    await until(buyer, 'document.querySelectorAll(".support-message").length===1');
    conversation = await evaluate(buyer, 'fetch("support").then(r=>r.json()).then(data=>data.conversation)');
    await send('Page.bringToFront', {}, manager);
    await until(manager, `document.querySelector('[data-support-contact="${conversation}"]')`);
    await until(manager, '!document.querySelector("[data-admin-unread]").hidden');
    assert.ok(await evaluate(manager, `document.querySelector('[data-support-contact="${conversation}"] .support-count')`));
    console.log('PASS new conversation and global unread badge arrive without reloading manager');
    await click(manager, `[data-support-contact="${conversation}"]`);
    await until(manager, 'document.querySelectorAll(".support-message").length===1');
    await evaluate(manager, 'document.querySelector(".support-compose textarea").value="Unsent answer remains here"');
    await evaluate(buyer, `fetch('support',{method:'POST',body:new URLSearchParams({action:'send',body:'Latest customer message',requestKey:crypto.randomUUID(),csrfToken:document.querySelector('[data-support]').dataset.csrf})}).then(r=>{if(!r.ok)throw new Error(r.status)})`);
    await until(manager, `document.querySelector('[data-support-contact="${conversation}"] p').textContent==='Latest customer message'`);
    assert.equal(await evaluate(manager, 'document.querySelector(".support-compose textarea").value'), 'Unsent answer remains here');
    assert.ok(await evaluate(manager, `document.querySelector('[data-support-contact="${conversation}"]').getAttribute('aria-pressed')==='true'`));
    console.log('PASS inbox refresh preserves current conversation and unsent reply');
    await evaluate(manager, `const input=document.querySelector('[data-inbox-filters] [name=q]');input.value='NoSuchConversation123';input.dispatchEvent(new Event('input',{bubbles:true}))`);
    await until(manager, 'document.querySelectorAll("[data-support-contact]").length===0');
    assert.equal(await evaluate(manager, 'document.querySelector(".support-compose textarea").value'), 'Unsent answer remains here');
    await click(manager,'[data-inbox-reset]');
    await until(manager, `document.querySelector('[data-support-contact="${conversation}"]')`);
    assert.equal(await evaluate(manager, 'document.querySelector(".support-compose textarea").value'), 'Unsent answer remains here');
    for (const width of [360, 390, 768, 960, 1280, 1920]) {
        await viewport(manager, width);
        await fits(manager, width, '.header-chat, .support-compose button, .account-dropdown summary');
        if ([390, 1280].includes(width)) await shot(manager, 'manager-chat-' + width);
    }
    const email = 'commerce_' + randomUUID().replaceAll('-', '') + '@example.test';
    sql(`INSERT INTO accounts(email,display_name,role,password_hash) VALUES('${email}','Commerce browser','CUSTOMER','unused fixture')`);
    owner = Number(sql(`SELECT id FROM accounts WHERE email='${email}'`));
    const key = randomUUID();
    sql(`INSERT INTO orders(customer_id,request_key,recipient,phone,address,status,total,payment_method,payment_status)
        VALUES(${owner},'${key}','Commerce browser','0900000000','Test address','CANCELLED',100000,'BANK_TRANSFER','REFUND_PENDING')`);
    const order = sql(`SELECT id FROM orders WHERE request_key='${key}'`);
    const product = sql('SELECT id FROM products ORDER BY id LIMIT 1');
    sql(`INSERT INTO order_items(order_id,product_id,product_name,unit_price,quantity,original_price) VALUES(${order},${product},'Discounted speaker',100000,1,200000)`);
    await navigate(manager, '/admin/orders?id=' + order);
    for (const width of [360, 390, 768, 1280]) {
        await viewport(manager, width); await fits(manager, width);
        assert.ok(await evaluate(manager, `document.querySelector('[name=action][value=refund]') && document.body.textContent.includes('Đã tiết kiệm')`));
        if ([390, 1280].includes(width)) await shot(manager, 'refund-form-' + width);
    }
    await evaluate(manager, `document.querySelector('#refund-note').value='Refund transfer reference 123';document.querySelector('[name=action][value=refund]').click()`);
    await until(manager, 'document.querySelector(".refund-receipt")');
    await viewport(manager, 390); await fits(manager, 390); await shot(manager, 'refund-receipt-390');
    assert.equal(sql('SELECT payment_status FROM orders WHERE id=' + order), 'REFUNDED');
    console.log('PASS manager refund form receipt and frozen savings on mobile and desktop');
    console.log('COMMERCE_BROWSER_PASS');
} finally {
    try {
        if (conversation) sql('DELETE FROM support_conversations WHERE id=' + Number(conversation));
        if (owner) {
            sql('DELETE FROM order_items WHERE order_id IN(SELECT id FROM orders WHERE customer_id=' + owner + ')');
            sql('DELETE FROM orders WHERE customer_id=' + owner);
            sql('DELETE FROM accounts WHERE id=' + owner);
        }
    } finally {
        for (const browserContextId of contexts) await send('Target.disposeBrowserContext', {browserContextId});
        socket.close();
    }
}
