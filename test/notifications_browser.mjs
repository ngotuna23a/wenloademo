import {pbkdf2Sync, randomBytes} from 'node:crypto';
import assert from 'node:assert/strict';
import fs from 'node:fs/promises';
import path from 'node:path';
import {spawnSync} from 'node:child_process';
import {randomUUID} from 'node:crypto';

const base = (process.argv.slice(2).find(argument => !argument.startsWith('--'))
    || 'http://127.0.0.1:18081/Webbanloa').replace(/\/$/, '');
if (base !== 'http://127.0.0.1:18081/Webbanloa') throw new Error('Use the isolated shop on port 18081');
const output = path.resolve('build/notifications-ui');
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

let owner;
let conversation;
async function customerLogin(session,email,password) {
    await navigate(session,'/login');
    await evaluate(session,`document.querySelector('[name=username]').value=${JSON.stringify(email)};document.querySelector('[name=password]').value=${JSON.stringify(password)}`);
    await click(session,'.login-form button[type=submit]');
    await until(session,'!location.pathname.endsWith("/login") && document.readyState==="complete"');
}
async function transition(manager,id,status) {
    assert.equal(await evaluate(manager,`fetch(${JSON.stringify(base+'/admin/orders')},{method:'POST',body:new URLSearchParams({id:${JSON.stringify(String(id))},status:${JSON.stringify(status)},csrfToken:document.querySelector('.account-options [name=csrfToken]').value})}).then(response=>response.status)`),200);
}
try {
    const email='notification_'+randomUUID().replaceAll('-','')+'@example.test';
    const password='NotificationFixture123';
    const salt=randomBytes(16);
    const hash='100000:'+salt.toString('base64')+':'+pbkdf2Sync(password,salt,100000,32,'sha256').toString('base64');
    sql(`INSERT INTO accounts(email,display_name,role,password_hash) VALUES('${email}','Notification customer','CUSTOMER','${hash}')`);
    owner=Number(sql(`SELECT id FROM accounts WHERE email='${email}'`));
    const orderKey=randomUUID();
    sql(`INSERT INTO orders(customer_id,request_key,recipient,phone,address,status,total) VALUES(${owner},'${orderKey}','Notification fixture','0900000000','Test address','PENDING',1000)`);
    const order=Number(sql(`SELECT id FROM orders WHERE request_key='${orderKey}'`));
    const buyer=await page(); await customerLogin(buyer,email,password);
    await viewport(buyer,1280); await navigate(buyer,'/products');
    await until(buyer,'document.querySelector("[data-notification-status]").textContent && document.querySelector("[data-notification-read-all]").disabled');
    const manager=await page(); await login(manager,true);
    await send('Page.bringToFront',{},buyer);
    await transition(manager,order,'CONFIRMED');
    await until(buyer,'!document.querySelector("[data-notification-count]").hidden && document.querySelector("[data-notification-count]").textContent==="1"');
    await transition(manager,order,'SHIPPING');
    await until(buyer,'document.querySelector("[data-notification-count]").textContent==="2"');
    console.log('PASS live confirmation and shipping notifications while browsing products');
    await click(buyer,'.notification-menu summary');
    await until(buyer,'document.querySelectorAll(".notification-list a").length===2');
    for(const width of [360,390,768,960,1280,1920]) {
        await viewport(buyer,width);
        assert.ok(await evaluate(buyer,'document.documentElement.scrollWidth<=innerWidth+1'),'Header overflow '+width);
        const bounds=await evaluate(buyer,`(()=>{const b=document.querySelector('.notification-panel').getBoundingClientRect();const names=['.brand','.notification-menu summary','.account-dropdown summary'];const boxes=names.map(name=>document.querySelector(name).getBoundingClientRect());return {panel:b.left>=0&&b.right<=innerWidth&&b.top>=0&&b.bottom<=innerHeight,header:boxes.every((box,index)=>index===0||box.left>=boxes[index-1].right-1),touch:boxes.slice(1).every(box=>box.width>=44&&box.height>=44)};})()`);
        assert.ok(bounds.panel&&bounds.header&&bounds.touch,'Notification panel bounds '+width);
        if([390,1280].includes(width)) await shot(buyer,'order-notifications-'+width);
    }
    await click(buyer,'.notification-list a');
    await until(buyer,'location.pathname.endsWith("/orders") && location.search.includes("id='+order+'")');
    await until(buyer,'document.querySelector("[data-notification-count]").textContent==="1"');
    await click(buyer,'.notification-menu summary');
    await click(buyer,'[data-notification-read-all]');
    await until(buyer,'document.querySelector("[data-notification-count]").hidden');
    await navigate(buyer,'/products');
    await until(buyer,'document.querySelector("[data-notification-read-all]").disabled');
    assert.ok(await evaluate(buyer,'document.querySelector("[data-notification-count]").hidden'));
    console.log('PASS notification deep link individual read read-all and reload persistence');
    await click(buyer,'.support-launch');
    await evaluate(buyer,'document.querySelector(".support-compose textarea").value="Please check my speaker order"');
    await click(buyer,'.support-compose button');
    await until(buyer,'document.querySelectorAll(".support-message").length===1');
    conversation=await evaluate(buyer,'fetch("support").then(r=>r.json()).then(data=>data.conversation)');
    await click(buyer,'[data-support-close]');
    await navigate(manager,'/admin/chat');
    await click(manager,`[data-support-contact="${conversation}"]`);
    await until(manager,'document.querySelectorAll(".support-message").length===1');
    await evaluate(manager,'document.querySelector(".support-compose textarea").value="The shop has replied to your order question"');
    await click(manager,'.support-compose button');
    await until(manager,'document.querySelectorAll(".support-message").length===2');
    await send('Page.bringToFront',{},buyer);
    await until(buyer,'!document.querySelector("[data-support-unread]").hidden && document.querySelector("[data-support-unread]").textContent==="1"');
    assert.equal(await evaluate(buyer,'fetch("support?summary=1").then(r=>r.json()).then(data=>data.unread)'),1);
    await navigate(buyer,'/products?id=1');
    await until(buyer,'!document.querySelector("[data-support-unread]").hidden');
    await viewport(buyer,390); await shot(buyer,'chat-unread-390');
    await click(buyer,'.support-launch');
    await until(buyer,'document.querySelectorAll(".support-message").length===2');
    await until(buyer,'document.querySelector("[data-support-unread]").hidden');
    assert.equal(await evaluate(buyer,'fetch("support?summary=1").then(r=>r.json()).then(data=>data.unread)'),0);
    console.log('PASS customer chat reply badge arrives while closed persists between pages and clears after reading');
    sql(`INSERT INTO order_items(order_id,product_id,product_name,unit_price,quantity) VALUES(${order},1,'Preview speaker',1000,2)`);
    await navigate(buyer,'/orders');
    assert.ok(await evaluate(buyer,'document.querySelector(".order-preview").textContent.includes("Preview speaker")'));
    const paymentKey=randomUUID();
    sql(`INSERT INTO orders(customer_id,request_key,recipient,phone,address,status,total,payment_method,payment_status,payment_due_at) VALUES(${owner},'${paymentKey}','Bank buyer','0900000000','Test','PENDING',1000,'BANK_TRANSFER','UNPAID',NOW()+INTERVAL 1 DAY)`);
    await navigate(buyer,'/orders');
    assert.ok(await evaluate(buyer,'document.querySelector(".payment-waiting").textContent.includes("Hạn")'));
    for(let index=0;index<21;index++) sql(`INSERT INTO order_notifications(customer_id,order_id,event_type,title,body) VALUES(${owner},${order},'PAGING_${index}','Paging fixture','Body')`);
    await click(buyer,'.notification-menu summary');
    await until(buyer,'!document.querySelector("[data-notification-more]").hidden');
    await click(buyer,'[data-notification-more]');
    await until(buyer,'document.querySelectorAll("[data-notification-list] a").length>20');
    const olderLink=await evaluate(buyer,'document.querySelectorAll("[data-notification-list] a")[20].getAttribute("data-notification-id")');
    await click(buyer,'[data-notification-id="'+olderLink+'"]');
    await until(buyer,'location.pathname.endsWith("/orders")');
    assert.equal(sql('SELECT read_at IS NOT NULL FROM order_notifications WHERE id='+olderLink),'1');
    console.log('PASS customer order preview bank deadline and notification 21 read');
    console.log('NOTIFICATIONS_BROWSER_PASS');
} finally {
    try {
        if(owner) {
            sql('DELETE FROM order_items WHERE order_id IN(SELECT id FROM orders WHERE customer_id='+owner+')');
            sql('DELETE FROM orders WHERE customer_id='+owner);
            sql('DELETE FROM accounts WHERE id='+owner);
        }
    } finally {
        for(const browserContextId of contexts) await send('Target.disposeBrowserContext',{browserContextId});
        socket.close();
    }
}
