import assert from 'node:assert/strict';
import fs from 'node:fs/promises';
import path from 'node:path';
import {execFileSync} from 'node:child_process';

const base = (process.argv[2] || 'http://127.0.0.1:18081/Webbanloa').replace(/\/$/, '');
const output = path.resolve('build/shop-bot-ui');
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


assert.equal(base, 'http://127.0.0.1:18081/Webbanloa', 'Disposable only');
const mysql=['--no-defaults','--protocol=TCP','--host=127.0.0.1','--port=13316','--user=root','--default-character-set=utf8mb4','webloa_redesign_verify'];
const sql=query=>execFileSync('C:/xampp/mysql/bin/mysql.exe',[...mysql,'-e',query],{encoding:'utf8'});
const results=[]; let conv=0;
try {
    const s=await page();
    await navigate(s,'/products');
    await evaluate(s,`document.querySelector('.support-launch').click()`);
    await until(s,`!document.querySelector('.support-panel').hidden`);
    await evaluate(s,`document.querySelector('.support-compose textarea').value='Xin chao';document.querySelector('.support-compose').requestSubmit()`);
    await until(s,`document.querySelectorAll('.support-message').length===2`);
    conv=await evaluate(s,`fetch(document.querySelector('[data-support]').dataset.endpoint).then(r=>r.json()).then(d=>d.conversation)`);
    sql(`INSERT INTO support_messages(conversation_id,request_key,sender_role,body) VALUES (${conv},UUID(),'BOT','QA product [SP:31] [SP:32] <img src=x onerror=alert(1)>')`);
    await until(s,`!!document.querySelector('.support-message a')`);
    assert.equal(await evaluate(s,`document.querySelector('.support-message a').href`),base+'/products?id=31');
    assert.equal(await evaluate(s,`document.querySelectorAll('.support-message img[onerror],.support-message script').length`),0);
    assert.equal(await evaluate(s,`document.querySelectorAll('.support-product img').length`),2);
    assert.ok(await evaluate(s,`document.querySelector('.support-product').textContent.includes('Giá hiện tại')`));
    await viewport(s,390);
    await shot(s,'product-card-390');
    await evaluate(s,`document.querySelector('[data-support-suggest="Đặt hàng như thế nào?"]').click()`);
    assert.equal(await evaluate(s,`document.querySelector('.support-compose textarea').value`),'Đặt hàng như thế nào?');
    await evaluate(s,`document.querySelector('.support-compose textarea').value='nó pin bao lâu';document.querySelector('.support-compose').requestSubmit()`);
    await until(s,`document.querySelector('[data-support-messages]').textContent.includes('mẫu thứ nhất/thứ hai')`);
    await new Promise(r=>setTimeout(r,600));
    await evaluate(s,`document.querySelector('.support-compose textarea').value='mẫu thứ hai pin bao lâu';document.querySelector('.support-compose').requestSubmit()`);
    await until(s,`[...document.querySelectorAll('.support-message')].at(-1)?.querySelector('a')?.href.includes('id=32')`);
    await new Promise(r=>setTimeout(r,600));
    await evaluate(s,`document.querySelector('.support-compose textarea').value='Đặt hàng và giao hàng thế nào';document.querySelector('.support-compose').requestSubmit()`);
    await until(s,`[...document.querySelectorAll('.support-message a')].some(a=>a.textContent==='Mở Giỏ hàng')`);
    assert.equal(await evaluate(s,`[...document.querySelectorAll('.support-message a')].find(a=>a.textContent==='Mở Giỏ hàng').href`),base+'/products?action=cart');
    assert.ok(await evaluate(s,`[...document.querySelectorAll('.support-message')].at(-1).textContent.includes('3–5 ngày')`));
    await new Promise(r=>setTimeout(r,600));
    await evaluate(s,`document.querySelector('.support-compose textarea').value='trả hàng ntn';document.querySelector('.support-compose').requestSubmit()`);
    await until(s,`[...document.querySelectorAll('.support-message a')].some(a=>a.textContent==='Mở Đơn của tôi')`);
    assert.equal(await evaluate(s,`[...document.querySelectorAll('.support-message a')].find(a=>a.textContent==='Mở Đơn của tôi').href`),base+'/orders');
    sql(`INSERT INTO support_messages(conversation_id,request_key,sender_role,body) VALUES (${conv},UUID(),'CUSTOMER','[SHOP:orders] <script>alert(1)</script>'),(${conv},UUID(),'BOT','[SHOP:admin] [SHOP:https://evil.example]')`);
    await until(s,`document.querySelector('[data-support-messages]').textContent.includes('[SHOP:admin]')`);
    assert.equal(await evaluate(s,`[...document.querySelectorAll('.support-message')].filter(a=>a.dataset.own==='true').flatMap(a=>[...a.querySelectorAll('a,script')]).length`),0);
    assert.ok(await evaluate(s,`[...document.querySelectorAll('.support-message a')].every(a=>new URL(a.href).origin===location.origin && !a.href.includes('/admin'))`));
    for(const width of [360,390,768,1024,1280,1440,1920]) {
        await viewport(s,width,900);
        await new Promise(r=>setTimeout(r,100));
        const check=await evaluate(s,`(()=>{const panel=document.querySelector('.support-panel').getBoundingClientRect(),form=document.querySelector('.support-compose').getBoundingClientRect();return {width:innerWidth,overflow:document.documentElement.scrollWidth>innerWidth,composeInside:form.bottom<=panel.bottom+1 && form.top>=panel.top,visibleLog:document.querySelector('[data-support-messages]').clientHeight>0};})()`);
        results.push(check);assert.ok(!check.overflow && check.composeInside && check.visibleLog,JSON.stringify(check));
        if(width===390 || width===1280) await shot(s,'chat-'+width);
    }
    await viewport(s,390,450);
    await new Promise(r=>setTimeout(r,150));
    const keyboard=await evaluate(s,`(()=>{const panel=document.querySelector('.support-panel').getBoundingClientRect(),form=document.querySelector('.support-compose').getBoundingClientRect();return {composeBottom:form.bottom,panelBottom:panel.bottom,viewport:innerHeight,visibleLog:document.querySelector('[data-support-messages]').clientHeight};})()`);
    await shot(s,'keyboard-390');
    assert.ok(keyboard.composeBottom<=keyboard.panelBottom+1 && keyboard.composeBottom<=keyboard.viewport && keyboard.visibleLog>0,JSON.stringify(keyboard));
    await viewport(s,390,900);
    await evaluate(s,`document.querySelector('[data-support-mode]').click()`);
    await until(s,`document.querySelector('[data-support-mode]').dataset.mode==='auto'`);
    assert.equal(await evaluate(s,`document.querySelector('[data-support-suggestions]').hidden`),true);
    await new Promise(r=>setTimeout(r,600));
    await evaluate(s,`document.querySelector('[data-support-mode]').click()`);
    await until(s,`document.querySelector('[data-support-mode]').dataset.mode==='human'`);
    const manager=await page();
    await navigate(manager,'/login');
    await evaluate(manager,`document.querySelector('input[name=username]').value='managerdemo';document.querySelector('input[name=password]').value='manager123';document.querySelector('input[name=username]').form.requestSubmit()`);
    await until(manager,`location.pathname.includes('/admin')`);
    await navigate(manager,'/admin/chat?insights=1&conversation='+conv);
    await until(manager,`!!document.querySelector('.bot-metrics')`);
    await until(manager,`document.querySelector('[data-support]').dataset.conversation==='${conv}' && !document.querySelector('.support-compose').hidden`);
    for(const width of [360,390,768,1024,1280,1440,1920]) {
        await viewport(manager,width);
        assert.equal(await evaluate(manager,`document.documentElement.scrollWidth>innerWidth`),false,'manager overflow '+width);
    }
    await viewport(manager,1280);
    await shot(manager,'manager-insights-1280');
    await fs.mkdir(output,{recursive:true});await fs.writeFile(path.join(output,'results.json'),JSON.stringify({results,keyboard},null,2));
    console.log('SHOP_BOT_BROWSER_PASS 7 widths, keyboard viewport, internal links, XSS, mode controls');
} finally {
    if(conv) sql(`DELETE FROM support_conversations WHERE id=${conv} AND customer_id IS NULL`);
    for(const browserContextId of contexts) await send('Target.disposeBrowserContext',{browserContextId}).catch(()=>{});
    socket.close();
}
