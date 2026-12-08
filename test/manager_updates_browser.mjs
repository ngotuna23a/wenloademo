import {pbkdf2Sync, randomBytes} from 'node:crypto';
import assert from 'node:assert/strict';
import fs from 'node:fs/promises';
import path from 'node:path';
import {spawnSync} from 'node:child_process';
import {randomUUID} from 'node:crypto';

const base = (process.argv.slice(2).find(argument => !argument.startsWith('--'))
    || 'http://127.0.0.1:18081/Webbanloa').replace(/\/$/, '');
if (base !== 'http://127.0.0.1:18081/Webbanloa') throw new Error('Use the isolated shop on port 18081');
const output = path.resolve('build/manager-update-ui');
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

const fixture = 'manager_' + randomUUID().replaceAll('-', '');
let owner;
let products = [];
try {
    sql(`INSERT INTO accounts(email,display_name,role,password_hash) VALUES('${fixture}@example.test','Manager review','CUSTOMER','unused fixture')`);
    owner = Number(sql(`SELECT id FROM accounts WHERE email='${fixture}@example.test'`));
    const orderIds = [];
    for (const [status,payment] of [['PENDING','UNPAID'],['COMPLETED','PAID'],['CANCELLED','REFUND_PENDING'],['CONFIRMED','UNPAID']]) {
        const key=randomUUID();
        sql(`INSERT INTO orders(customer_id,request_key,recipient,phone,address,status,total,payment_method,payment_status,payment_due_at,received_at)
            VALUES(${owner},'${key}','Manager review','0900000000','Test address','${status}',1000,'BANK_TRANSFER','${payment}',DATE_ADD(NOW(),INTERVAL 1 DAY),NOW())`);
        orderIds.push(Number(sql(`SELECT id FROM orders WHERE request_key='${key}'`)));
    }
    sql(`INSERT INTO order_returns(order_id,reason) VALUES(${orderIds[1]},'Return fixture')`);
    for(const stock of [0,9,10]) {
        sql(`INSERT INTO products(name,brand,category,price,power,image_url,sales_count,stock,active,discount_percent)
            SELECT '${fixture}_${stock}',brand,category,1000000,power,image_url,0,${stock},1,10 FROM products ORDER BY id LIMIT 1`);
        const id=Number(sql(`SELECT id FROM products WHERE name='${fixture}_${stock}'`)); products.push(id);
        sql(`INSERT INTO product_content(product_id,description,specs,gallery) SELECT ${id},description,specs,gallery FROM product_content ORDER BY product_id LIMIT 1`);
    }
    const manager=await page(); await login(manager,true);
    sql(`INSERT INTO manager_notifications(order_id,event_type,title,body) VALUES(${orderIds[0]},'NEW_ORDER','New order fixture','Open order')`);
    await navigate(manager,'/admin/dashboard');
    await until(manager,'!document.querySelector("[data-notification-count]").hidden');
    await click(manager,'.notification-menu summary');
    await until(manager,`[...document.querySelectorAll('[data-notification-list] a')].some(a=>new URL(a.href).searchParams.get('id')==='${orderIds[0]}')`);
    await evaluate(manager,`[...document.querySelectorAll('[data-notification-list] a')].find(a=>new URL(a.href).searchParams.get('id')==='${orderIds[0]}').click()`);
    await until(manager,`location.search.includes('id=${orderIds[0]}') && document.querySelector('.order-state-form')`);
    assert.equal(sql(`SELECT COUNT(*) FROM manager_notification_reads r JOIN manager_notifications n ON n.id=r.notification_id WHERE n.order_id=${orderIds[0]}`),'1');
    assert.equal(sql(`SELECT status FROM orders WHERE id=${orderIds[0]}`),'PENDING');
    await navigate(manager,'/admin/dashboard');
    assert.equal(await evaluate(manager,'document.querySelectorAll(".work-queues a").length'),4);
    assert.equal(await evaluate(manager,'document.querySelectorAll(".revenue-chart li").length'),7);
    await viewport(manager,1280);
    assert.equal(await evaluate(manager,'getComputedStyle(document.querySelector(".work-queues")).display'),'grid');
    assert.equal(await evaluate(manager,'new Set([...document.querySelectorAll(".work-queues a")].map(a=>a.getBoundingClientRect().top)).size'),1);
    await shot(manager,'dashboard-1280');
    for(const [work,id] of [['new',orderIds[0]],['returns',orderIds[1]],['refunds',orderIds[2]]]) {
        await navigate(manager,'/admin/orders?work='+work);
        assert.ok(await evaluate(manager,`Array.from(document.querySelectorAll('.order-list-row')).some(link=>new URL(link.href).searchParams.get('id')==='${id}')`));
        await evaluate(manager,`[...document.querySelectorAll('.order-list-row')].find(link=>new URL(link.href).searchParams.get('id')==='${id}').click()`);
        await until(manager,'document.querySelector(".breadcrumb a")');
        assert.equal(await evaluate(manager,'new URL(document.querySelector(".breadcrumb a").href).searchParams.get("work")'),work);
    }
    await navigate(manager,'/admin/orders?id='+orderIds[3]+'&back='+encodeURIComponent('work=new&page=1'));
    assert.ok(await evaluate(manager,'document.querySelector(".order-state-form button").disabled'));
    assert.equal(await evaluate(manager,'document.querySelectorAll("select[name=status]").length'),0);
    await click(manager,'button[value=payment]');
    await until(manager,'document.querySelector("[data-payment=PAID]")');
    assert.equal(await evaluate(manager,'new URL(document.querySelector(".breadcrumb a").href).searchParams.get("work")'),'new');
    assert.equal(await evaluate(manager,'document.querySelector(".order-state-form button").disabled'),false);
    await click(manager,'.order-state-form button');
    await until(manager,'document.querySelector("[data-status=SHIPPING]")');
    console.log('PASS task queues and normal bank payment-to-shipping action');
    for(const [filter,expected] of [['empty',[products[0]]],['low',[products[1]]]]) {
        await navigate(manager,'/admin/products?q='+fixture+'&stock='+filter);
        const ids=await evaluate(manager,'[...document.querySelectorAll(".inventory-list li a")].map(a=>Number(new URL(a.href).searchParams.get("id")))');
        assert.deepEqual(ids,expected);
    }
    await navigate(manager,'/admin/products?q='+fixture+'&sort=stock');
    assert.deepEqual(await evaluate(manager,'[...document.querySelectorAll(".inventory-list li a")].map(a=>Number(new URL(a.href).searchParams.get("id")))'),products);
    await navigate(manager,'/admin/products?id='+products[1]+'&back='+encodeURIComponent('q='+fixture+'&sort=stock&page=1'));
    assert.ok(await evaluate(manager,'document.querySelector("[data-specs-editor]").hidden===false && document.querySelectorAll(".spec-editor-row").length>1'));
    await evaluate(manager,`document.querySelector('[name=price]').value='1000000';document.querySelector('[name=discountPercent]').value='10';document.querySelector('[name=price]').dispatchEvent(new Event('input',{bubbles:true}))`);
    assert.ok(await evaluate(manager,'document.querySelector("[data-price-preview]").textContent.includes("900.000")'));
    const originalSpecs=sql('SELECT specs FROM product_content WHERE product_id='+products[1]);
    for(const width of [360,390,768,1280]) {
        await viewport(manager,width); await fits(manager,width,'.spec-editor-row button, .edit-actions .button');
        if([390,1280].includes(width)) await shot(manager,'editor-'+width);
    }
    await click(manager,'.edit-actions button[type=submit]');
    await until(manager,'location.search.includes("saved=1")');
    assert.equal(sql('SELECT specs FROM product_content WHERE product_id='+products[1]),originalSpecs);
    assert.equal(await evaluate(manager,'new URL(document.querySelector(".inventory-heading a").href).searchParams.get("q")'),fixture);
    await navigate(manager,'/admin/products');
    const firstPage=await evaluate(manager,'[...document.querySelectorAll(".inventory-list li a")].map(a=>new URL(a.href).searchParams.get("id"))');
    assert.equal(firstPage.length,20);
    await navigate(manager,'/admin/products?page=2');
    const secondPage=await evaluate(manager,'[...document.querySelectorAll(".inventory-list li a")].map(a=>new URL(a.href).searchParams.get("id"))');
    assert.ok(secondPage.length>0 && secondPage.length<=20 && secondPage.every(id=>!firstPage.includes(id)));
    console.log('PASS stock boundaries sorting live price preview and legacy specifications round-trip');
    await navigate(manager,'/admin/dashboard');
    const beforeRevenue=await evaluate(manager,'Number(document.querySelector("[data-metric=revenue]").dataset.value)');
    sql('UPDATE orders SET total=total+1000 WHERE id='+orderIds[1]);
    await until(manager,'Number(document.querySelector("[data-metric=revenue]").dataset.value)==='+String(beforeRevenue+1000));
    sql('UPDATE orders SET total=total-1000 WHERE id='+orderIds[1]);
    for(let i=0;i<21;i++) sql(`INSERT INTO manager_notifications(order_id,event_type,title,body) VALUES(${orderIds[0]},'PAGING_${i}','Paging fixture','Older notification')`);
    await click(manager,'.notification-menu summary');
    await until(manager,'!document.querySelector("[data-notification-more]").hidden');
    await click(manager,'[data-notification-more]');
    await until(manager,'document.querySelectorAll("[data-notification-list] a").length>20');
    assert.equal(await evaluate(manager,'document.querySelectorAll(".management-nav [data-admin-unread]").length'),0);
    console.log('PASS live revenue refresh notification pagination and single chat badge');

    const actor=sql("SELECT id FROM accounts WHERE username='managerdemo'");
    const reason=Buffer.from('Hủy đơn TS-'+orderIds[0],'utf8').toString('hex');
    sql(`INSERT INTO inventory_movements(product_id,actor_id,delta,reason) VALUES(${products[0]},${actor},1,CONVERT(0x${reason} USING utf8mb4))`);
    await navigate(manager,'/admin/stock?q='+fixture);
    assert.ok(await evaluate(manager,`!!document.querySelector('a[href*="/admin/orders?id=${orderIds[0]}"]')`));
    await click(manager,'.ledger-list a[href*="/admin/orders?id="]');
    await until(manager,'document.querySelector(".breadcrumb a")?.href.includes("/admin/stock?")');
    await click(manager,'.breadcrumb a');
    await until(manager,'location.pathname.endsWith("/admin/stock")');
    assert.equal(await evaluate(manager,'new URL(location.href).searchParams.get("q")'),fixture);

    for(const route of ['/admin/dashboard','/admin/stock?q='+fixture,'/admin/products?q='+fixture,'/admin/chat']) {
        await navigate(manager,route);
        for(const width of [360,390,768,1280]) {
            await viewport(manager,width); await fits(manager,width,'main .button, .work-queues a, .notification-menu summary, .header-chat');
            if(width===390) await shot(manager,'manager-'+route.split('/')[2].split('?')[0]+'-'+width);
        }
    }
    await navigate(manager,'/admin/chat');
    await evaluate(manager,`const f=document.querySelector('[data-inbox-filters]');f.elements.q.value='NoSuchCustomer123';f.elements.q.dispatchEvent(new Event('input',{bubbles:true}));`);
    await until(manager,'document.querySelector("[data-support-contacts]").textContent.includes("Không tìm thấy")');
    assert.equal(await evaluate(manager,'document.querySelectorAll("[data-support-contact]").length'),0);
    const data=await evaluate(manager,`fetch('chat?inbox=1&unread=1').then(r=>r.json())`);
    assert.ok(data.items.every(item=>item.unread>0));
    sql(`INSERT INTO order_items(order_id,product_id,product_name,unit_price,quantity) VALUES(${orderIds[1]},${products[0]},'Returned speaker fixture',1000,2)`);
    await navigate(manager,'/admin/orders?id='+orderIds[1]);
    await evaluate(manager,`document.querySelector('.return-review textarea').value='Accept return fixture'`);
    await click(manager,'button[value=approve]');
    await until(manager,'document.querySelector(".return-receiving input[type=number]")');
    for(const width of [390,1280]) {
        await viewport(manager,width); await fits(manager,width,'.return-receiving .button'); await shot(manager,'return-receiving-'+width);
    }
    const dashboard=await page(pageContexts.get(manager));
    await navigate(dashboard,'/admin/dashboard');
    const receivingCount=await evaluate(dashboard,'Number(document.querySelector("[data-work-count=receiving]").textContent)');
    assert.ok(receivingCount>0);
    await evaluate(manager,`document.querySelector('.return-receiving input[type=number]').value='1';document.querySelector('.return-receiving textarea').value='One damaged speaker'`);
    await click(manager,'.return-receiving button[type=submit]');
    await until(manager,'document.querySelector(".return-receiving") && !document.querySelector(".return-receiving form")');
    assert.equal(sql('SELECT stock FROM products WHERE id='+products[0]),'1');
    await until(dashboard,`Number(document.querySelector('[data-work-count=receiving]').textContent)===${receivingCount-1}`);
    console.log('MANAGER_UPDATES_BROWSER_PASS receipt UI, live dashboard, task queues inventory specs ledger chat filters and responsive layouts');
    for(const route of ['/admin/stock?from=bad','/admin/stock?from=2026-12-08&to=2026-01-01','/admin/products?sort=invalid','/admin/chat?inbox=1&unread=bad','/admin/orders?work=invalid']) {
        assert.equal(await evaluate(manager, `fetch(${JSON.stringify(base)}+${JSON.stringify(route)}).then(r=>r.status)`),400);
    }
} finally {
    try {
        if(owner) { sql('DELETE FROM order_items WHERE order_id IN(SELECT id FROM orders WHERE customer_id='+owner+')'); sql('DELETE FROM orders WHERE customer_id='+owner); sql('DELETE FROM accounts WHERE id='+owner); }
        if(products.length) {
            const ids=products.join(',');
            sql('DELETE FROM inventory_movements WHERE product_id IN('+ids+')');
            sql('DELETE FROM product_content WHERE product_id IN('+ids+')');
            sql('DELETE FROM products WHERE id IN('+ids+')');
        }
    } finally {
        for(const browserContextId of contexts) await send('Target.disposeBrowserContext',{browserContextId});
        socket.close();
    }
}
