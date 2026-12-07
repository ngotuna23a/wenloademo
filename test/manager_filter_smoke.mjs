import assert from 'node:assert/strict';
import fs from 'node:fs/promises';
import path from 'node:path';
import { execFileSync } from 'node:child_process';
import { randomUUID } from 'node:crypto';

const base = (process.argv[2] || 'http://127.0.0.1:18081/Webbanloa').replace(/\/$/, '');
const output = path.resolve('build/manager-filters');
const version = await fetch('http://127.0.0.1:19222/json/version').then(response => response.json());
const socket = new WebSocket(version.webSocketDebuggerUrl);
await new Promise((resolve, reject) => {
    socket.addEventListener('open', resolve, { once: true });
    socket.addEventListener('error', reject, { once: true });
});
let sequence = 0;
const pending = new Map();
const contexts = [];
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
async function page() {
    const { browserContextId } = await send('Target.createBrowserContext');
    contexts.push(browserContextId);
    const { targetId } = await send('Target.createTarget', { url: 'about:blank', browserContextId });
    const { sessionId } = await send('Target.attachToTarget', { targetId, flatten: true });
    await send('Page.enable', {}, sessionId);
    await send('Runtime.enable', {}, sessionId);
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
async function viewport(session, width) {
    await send('Emulation.setDeviceMetricsOverride', { width, height: 900, deviceScaleFactor: 1, mobile: width < 768 }, session);
}
async function shot(session, name) {
    await fs.mkdir(output, { recursive: true });
    await evaluate(session, 'Promise.all(Array.from(document.images).map(image => { image.loading = "eager"; return image.decode().catch(() => {}); }))');
    const data = await send('Page.captureScreenshot' , { format: 'png', captureBeyondViewport: true }, session);
    await fs.writeFile(path.join(output, name + '.png'), Buffer.from(data.data, 'base64'));
}


assert.equal(base, 'http://127.0.0.1:18081/Webbanloa', 'Use the disposable verification instance only');
const mysql = 'C:/xampp/mysql/bin/mysql.exe';
function sql(query) {
    return execFileSync(mysql, ['--no-defaults', '--protocol=TCP', '--host=127.0.0.1', '--port=13316', '--user=root', '--batch', '--skip-column-names', 'webloa_redesign_verify', '-e', query], { encoding: 'utf8' }).trim();
}
const fixtures = [];
function fixture(status) {
    const key = randomUUID();
    const customer = Number(sql("SELECT id FROM accounts WHERE username='customerdemo'"));
    assert.ok(customer > 0);
    const id = Number(sql(`INSERT INTO orders(customer_id,request_key,recipient,phone,address,status,total,created_at) VALUES(${customer},'${key}','Manager filter check','0911333444','Local UI verification','${status}',12345,'2026-01-01 12:00:00'); SELECT LAST_INSERT_ID();`));
    fixtures.push({ id, key });
    return id;
}
async function change(session, name, value, event = 'change') {
    await evaluate(session, `(() => { const input = document.querySelector('form[data-auto-filter] [name=${name}]'); input.value=${JSON.stringify(value)}; input.dispatchEvent(new Event(${JSON.stringify(event)}, {bubbles:true})); })()`);
}
async function queryIs(session, name, value) {
    await until(session, `(new URL(location.href)).searchParams.get(${JSON.stringify(name)}) === ${JSON.stringify(value)} && document.querySelector('form[data-auto-filter]').elements.namedItem(${JSON.stringify(name)})?.value === ${JSON.stringify(value)} && !document.querySelector('main[aria-busy="true"]')`);
}
try {
    const pendingOrder = fixture('PENDING');
    const completedOrder = fixture('COMPLETED');
    const manager = await page();
    await viewport(manager, 1280);
    await navigate(manager, '/login');
    await evaluate(manager, 'document.querySelector("[name=username]").value="managerdemo"; document.querySelector("[name=password]").value="manager123"; document.querySelector(".login-form").requestSubmit()');
    await until(manager, 'location.pathname.endsWith("/admin") && document.readyState === "complete"');
    await evaluate(manager, 'document.querySelector(".account-dropdown").open=true');
    assert.equal(await evaluate(manager, 'document.querySelectorAll(".account-nav > a[href$=dashboard]").length'), 0);
    assert.ok(await evaluate(manager, 'document.querySelector(".account-options a[href$=dashboard]") !== null'));
    assert.ok(await evaluate(manager, 'document.querySelector(".account-options a[href$=products]") !== null'));
    assert.ok(await evaluate(manager, 'document.querySelector(".account-options form[action$=logout] [name=csrfToken]").value.length > 0'));
    assert.ok(await evaluate(manager, '["none","normal"].includes(getComputedStyle(document.querySelector(".account-dropdown summary"),"::after").content)'));
    console.log('PASS manager navigation lives in account dropdown with POST logout');

    await navigate(manager, '/admin/orders');
    const previousLoads = loads.get(manager);
    assert.equal(await evaluate(manager, 'document.querySelectorAll("main .breadcrumb a[href$=admin]").length'), 0);
    assert.ok(await evaluate(manager, 'Array.from(document.querySelectorAll("form[data-auto-filter] select")).every(select=>getComputedStyle(select).appearance==="none")'));
    assert.ok(await evaluate(manager, 'Array.from(document.querySelectorAll("form[data-auto-filter] [data-filter-submit]")).every(button=>button.hidden)'));
    await change(manager, 'status', 'PENDING');
    await queryIs(manager, 'status', 'PENDING');
    assert.ok(await evaluate(manager, `document.querySelector('.order-list-row[href$="id=${pendingOrder}"]') !== null`));
    assert.equal(await evaluate(manager, `document.querySelector('.order-list-row[href$="id=${completedOrder}"]') !== null`), false);
    await change(manager, 'from', '2026-01-01'); await queryIs(manager, 'from', '2026-01-01');
    await change(manager, 'to', '2026-01-01'); await queryIs(manager, 'to', '2026-01-01');
    await evaluate(manager, 'document.querySelector("[name=phone]").focus(); document.querySelector("[name=phone]").value="0911"; document.querySelector("[name=phone]").setSelectionRange(4,4); document.querySelector("[name=phone]").dispatchEvent(new Event("input",{bubbles:true}))');
    await queryIs(manager, 'phone', '0911');
    assert.deepEqual(await evaluate(manager, '({name:document.activeElement.name,caret:document.activeElement.selectionStart})'), {name:'phone',caret:4});
    assert.equal(loads.get(manager), previousLoads, 'filters caused full navigation');
    console.log('PASS status/date/phone apply instantly and retain focus/caret');

    await evaluate(manager, `window.originalFetch=window.fetch; window.holdNext=true; window.fetch=(...args)=>{ if(window.holdNext && String(args[0]).includes('/admin/orders')) { window.holdNext=false; return new Promise(resolve=>{window.releaseStale=()=>resolve(window.originalFetch(...args));}); } return window.originalFetch(...args); };`);
    await change(manager, 'phone', '0999999999', 'input');
    await until(manager, 'typeof window.releaseStale === "function"');
    await change(manager, 'phone', '0911', 'input');
    await queryIs(manager, 'phone', '0911');
    await evaluate(manager, 'window.releaseStale(); window.fetch=window.originalFetch; new Promise(resolve=>setTimeout(resolve,500))');
    assert.ok(await evaluate(manager, `document.querySelector('.order-list-row[href$="id=${pendingOrder}"]') !== null`));
    assert.equal(await evaluate(manager, 'document.querySelector("[name=phone]").value'), '0911');
    console.log('PASS stale delayed response cannot overwrite a newer filter');

    await change(manager, 'status', 'COMPLETED'); await queryIs(manager, 'status', 'COMPLETED');
    assert.ok(await evaluate(manager, `document.querySelector('.order-list-row[href$="id=${completedOrder}"]') !== null`));
    await evaluate(manager, 'history.back()'); await queryIs(manager, 'status', 'PENDING');
    assert.equal(await evaluate(manager, 'document.querySelector("[name=status]").value'), 'PENDING');
    await evaluate(manager, 'document.querySelector(".order-filters > a").click()');
    await until(manager, 'location.search === "" && document.querySelector("[name=status]").value === ""');
    await change(manager, 'from', '2026-02-02'); await queryIs(manager, 'from', '2026-02-02');
    const validUrl = await evaluate(manager, 'location.href');
    await change(manager, 'to', '2026-01-01');
    await evaluate(manager, 'new Promise(resolve=>setTimeout(resolve,650))');
    assert.equal(await evaluate(manager, 'location.href'), validUrl, 'invalid dates were submitted');
    assert.equal(await evaluate(manager, 'document.querySelector("[name=to]").value'), '2026-01-01');
    console.log('PASS reset/back restore filters and invalid date range stays editable');

    await navigate(manager, '/admin/products');
    const inventoryLoads = loads.get(manager);
    await change(manager, 'q', 'Flip', 'input'); await queryIs(manager, 'q', 'Flip');
    assert.equal(await evaluate(manager, 'document.querySelectorAll(".inventory-list li").length'), 1);
    assert.ok(await evaluate(manager, 'Array.from(document.querySelectorAll(".inventory-product strong")).every(name=>name.textContent.includes("Flip"))'));
    await change(manager, 'state', 'active'); await queryIs(manager, 'state', 'active');
    await change(manager, 'stock', 'low'); await queryIs(manager, 'stock', 'low');
    assert.equal(loads.get(manager), inventoryLoads);
    assert.ok(await evaluate(manager, '!/[\u2190\u2192\u2197\u25be]/.test(document.querySelector("main").innerText)'));
    await viewport(manager, 390); assert.ok(await evaluate(manager, 'document.documentElement.scrollWidth <= innerWidth+1')); await shot(manager, 'inventory-mobile');
    console.log('PASS inventory search/state/stock apply without page reload');
    await navigate(manager, '/admin/stock'); const ledgerLoads = loads.get(manager);
    await change(manager, 'product', '1', 'input'); await queryIs(manager, 'product', '1');
    assert.equal(loads.get(manager), ledgerLoads);
    assert.ok(await evaluate(manager, 'document.documentElement.scrollWidth <= innerWidth+1'));
    console.log('PASS inventory ledger filter applies instantly');
    await navigate(manager, '/products'); await evaluate(manager, 'document.querySelector(".account-dropdown").open=true');
    await evaluate(manager, 'document.querySelector(".account-options a[href$=dashboard]").click()');
    await until(manager, 'location.pathname.endsWith("/admin/dashboard") && document.readyState === "complete"');
    await evaluate(manager, 'document.querySelector(".account-dropdown").open=true; document.querySelector(".account-options a[href$=products]").click()');
    await until(manager, 'location.pathname.endsWith("/products") && document.readyState === "complete"');
    await evaluate(manager, 'document.querySelector(".account-dropdown").open=true; document.querySelector(".account-options form").requestSubmit()');
    await until(manager, 'document.querySelector(".account-signin") !== null');
    console.log('PASS manager/store links and logout remain usable on mobile');
    console.log('MANAGER_FILTER_SMOKE_PASS');
} finally {
    for (const {id,key} of fixtures) sql(`DELETE FROM orders WHERE id=${id} AND request_key='${key}' AND recipient='Manager filter check'`);
    for (const browserContextId of contexts) await send('Target.disposeBrowserContext', {browserContextId});
    socket.close();
    console.log('RESTORED disposable filter order fixtures');
}
