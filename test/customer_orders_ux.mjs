import {spawnSync} from 'node:child_process';
import assert from 'node:assert/strict';
import fs from 'node:fs/promises';
import path from 'node:path';

const base = (process.argv[2] || 'http://127.0.0.1:18081/Webbanloa').replace(/\/$/, '');
const output = path.resolve('docs/screenshots/customer-orders-fix/after');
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
async function viewport(session, width, height = 900) {
    await send('Emulation.setDeviceMetricsOverride', { width, height, deviceScaleFactor: 1, mobile: width < 768 }, session);
}
async function shot(session, name) {
    await fs.mkdir(output, { recursive: true });
    await evaluate(session, 'Promise.all(Array.from(document.images).map(image => { image.loading = "eager"; return image.decode().catch(() => {}); }))');
    const data = await send('Page.captureScreenshot' , { format: 'png', captureBeyondViewport: true }, session);
    await fs.writeFile(path.join(output, name + '.png'), Buffer.from(data.data, 'base64'));
}


if(base!=='http://127.0.0.1:18081/Webbanloa') throw new Error('Use disposable instance 18081');
function sql(query) {
    const result=spawnSync('C:/xampp/mysql/bin/mysql.exe',['--no-defaults','--protocol=TCP','--host=127.0.0.1','--port=13316','--user=root','--batch','--skip-column-names','webloa_redesign_verify','-e',query],{encoding:'utf8'});
    assert.equal(result.status,0,'Disposable fixture query failed');return result.stdout.trim();
}
async function imagesLoaded(s) {
    await evaluate(s,'Promise.all(Array.from(document.querySelectorAll("main img")).map(i=>i.decode().catch(()=>{})))');
    assert.ok(await evaluate(s,'Array.from(document.querySelectorAll("main img")).every(i=>i.complete&&i.naturalWidth>0)'));
}
async function launcherSafe(s) {
    assert.ok(await evaluate(s,`(()=>{
        const launcher=document.querySelector('.support-launch');
        if(getComputedStyle(launcher.closest('[data-support]')).visibility==='hidden')return true;
        const box=launcher.getBoundingClientRect();
        return Array.from(document.querySelectorAll('main button,main input:not([type=hidden]),main select,main textarea,.order-open,.payment-choice')).filter(e=>e.getClientRects().length).every(e=>{const r=e.getBoundingClientRect();return r.bottom<=box.top||r.top>=box.bottom||r.right<=box.left||r.left>=box.right;});
    })()`),'Chat overlaps a control');
}
let order;
try {
    const s=await page();
    for(const route of ['/login','/register']) {
        await navigate(s,route);
        await evaluate(s,`document.querySelector('input[type=password]').value='Validation123!'`);
        await evaluate(s,`document.querySelector('.password-toggle').click()`);
        assert.equal(await evaluate(s,`document.querySelector('[name=password]').type`),'text');
        assert.equal(await evaluate(s,`document.querySelector('[name=password]').value`),'Validation123!');
        await evaluate(s,`document.querySelector('.password-toggle').click()`);
        assert.equal(await evaluate(s,`document.querySelector('[name=password]').type`),'password');
    }
    await navigate(s,'/login');
    await evaluate(s,`document.querySelector('[name=username]').value='customerdemo';document.querySelector('[name=password]').value='customer123';document.querySelector('.login-form button[type=submit]').click()`);
    await until(s,'!!document.querySelector(".account-dropdown")');
    const owner=sql("SELECT id FROM accounts WHERE username='customerdemo'");
    const key=crypto.randomUUID();
    sql(`INSERT INTO orders(customer_id,request_key,recipient,phone,address,status,total) VALUES(${owner},'${key}','UI fixture','0900000000','Test','PENDING',5000)`);
    order=sql(`SELECT id FROM orders WHERE request_key='${key}'`);
    sql(`INSERT INTO order_items(order_id,product_id,product_name,unit_price,quantity,original_price) VALUES(${order},1,'Speaker one',1000,2,1000),(${order},13,'Speaker two',1000,3,1000)`);
    await navigate(s,'/orders');await imagesLoaded(s);
    assert.ok(await evaluate(s,`document.querySelector('a[href*="?id=${order}&"]').textContent.includes('2 lo')`));
    await evaluate(s,`const i=document.querySelector('.order-preview img');i.src='images/missing-qa-test.jpg'`);
    await until(s,`document.querySelector('.order-preview img').src.endsWith('placeholder.svg')&&document.querySelector('.order-preview img').naturalWidth>0`);
    console.log('PASS old order images, multi-product preview and broken-image fallback');
    for(const route of ['/orders','/orders?id='+order,'/profile','/products?action=cart']) {
        await navigate(s,route);await imagesLoaded(s);
        for(const width of [360,390,768,1024,1280,1440,1920]) {
            await viewport(s,width);
            assert.ok(await evaluate(s,'document.documentElement.scrollWidth<=innerWidth+1'));
            const positions=await evaluate(s,'[0,...Array.from(document.querySelectorAll("main button,.order-open,main select")).slice(0,8).map(e=>e.getBoundingClientRect().top+scrollY-innerHeight+50)]');
            for(const top of positions) {
                await evaluate(s,`scrollTo(0,${Math.max(0,top)});new Promise(r=>requestAnimationFrame(()=>requestAnimationFrame(r)))`);
                await launcherSafe(s);
            }
            if([390,1280].includes(width)) {await evaluate(s,'scrollTo(0,0)');await shot(s,(route.includes('id=')?'order-detail':route.includes('profile')?'profile':route.includes('cart')?'cart':'orders')+'-'+width);}
        }
    }
    await navigate(s,'/profile');
    assert.equal(await evaluate(s,'document.querySelectorAll(".password-toggle").length'),3);
    await navigate(s,'/products?action=cart');
    assert.ok(await evaluate(s, `(() => {
        const rows=Array.from(document.querySelectorAll('[data-item-id]'));
        const units=rows.reduce((sum,row)=>sum+Number(row.querySelector('input[type=number]').value),0);
        return document.querySelector('#selected-count').textContent === rows.length+' loại · '+units+' sản phẩm';
    })()`));
    await evaluate(s,'document.querySelector("#select-all").click()');
    assert.ok(await evaluate(s,'document.querySelector("#selected-count").textContent.startsWith("0 ")'));
    await evaluate(s, `const first=document.querySelector('[name=selected_items]');first.checked=true;first.dispatchEvent(new Event('change',{bubbles:true}))`);
    assert.ok(await evaluate(s, `(() => {
        const row=document.querySelector('[name=selected_items]').closest('[data-item-id]');
        return document.querySelector('#selected-count').textContent === '1 loại · '+row.querySelector('input[type=number]').value+' sản phẩm';
    })()`));
    await navigate(s,'/products?id=1');await evaluate(s,'document.querySelector("button[value=buy]").click()');
    await until(s,'location.pathname.endsWith("/checkout")&&document.querySelector(".payment-options")');
    await imagesLoaded(s);
    for(const width of [360,390,768,1024,1280,1440,1920]) {
        await viewport(s,width);await evaluate(s,'new Promise(r=>requestAnimationFrame(()=>requestAnimationFrame(r)))');await launcherSafe(s);
        assert.ok(await evaluate(s,'document.documentElement.scrollWidth<=innerWidth+1'));
        if([390,1280].includes(width))await shot(s,'checkout-'+width);
    }
    await evaluate(s,'document.querySelector(".support-launch").click()');
    await until(s,'!document.querySelector(".support-panel").hidden');
    await viewport(s,390,450);
    await evaluate(s,'new Promise(r=>requestAnimationFrame(()=>requestAnimationFrame(r)))');
    assert.ok(await evaluate(s,`(()=>{const r=document.querySelector('.support-compose').getBoundingClientRect();return r.top>=0&&r.bottom<=innerHeight})()`));
    console.log('PASS responsive controls, chat avoidance, short viewport, password toggles, cart selection and checkout thumbnails');
    console.log('CUSTOMER_ORDERS_UX_PASS');
} finally {
    if(order){sql('DELETE FROM order_items WHERE order_id='+order);sql('DELETE FROM orders WHERE id='+order);}
    for(const browserContextId of contexts)await send('Target.disposeBrowserContext',{browserContextId});socket.close();
}
