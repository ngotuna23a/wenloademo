import assert from 'node:assert/strict';
import fs from 'node:fs/promises';
import path from 'node:path';
import {execFileSync} from 'node:child_process';

const base = (process.argv[2] || 'http://127.0.0.1:18081/Webbanloa').replace(/\/$/, '');
const output = path.resolve('build/serverless-ui');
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


assert.equal(base,'http://127.0.0.1:18081/Webbanloa','Disposable only');
let requests=0;
socket.addEventListener('message',event=>{const m=JSON.parse(event.data);if(m.method==='Network.requestWillBeSent' && /\/(support|notifications|admin\/chat|admin\/dashboard)(\?|$)/.test(new URL(m.params.request.url).pathname+new URL(m.params.request.url).search)) requests++;});
try {
    const s=await page();await send('Network.enable',{},s);
    await send('Page.addScriptToEvaluateOnNewDocument',{source:`window.__idleAdvance=0;const originalNow=performance.now.bind(performance);Object.defineProperty(performance,'now',{value:()=>originalNow()+window.__idleAdvance});`},s);
    async function idleCheck(route) {
        await navigate(s,route);
        await until(s,`!!window.shopActivity`);
        assert.equal(await evaluate(s,`document.querySelector('[data-serverless]').dataset.serverless`),'true');
        await new Promise(r=>setTimeout(r,600));
        await evaluate(s,`window.__idleAdvance=61000;document.dispatchEvent(new Event('scroll'));document.getElementById('header-search')?.focus()`);
        assert.equal(await evaluate(s,`window.shopActivity.active()`),false);
        const before=requests;await new Promise(r=>setTimeout(r,11500));
        assert.equal(requests,before,route+' idle requests');
        assert.equal(await evaluate(s,`window.shopActivity.active()`),false,'DOM focus must not renew activity');
        await send('Input.dispatchKeyEvent',{type:'keyDown',key:'Shift',code:'ShiftLeft',windowsVirtualKeyCode:16},s);
        await send('Input.dispatchKeyEvent',{type:'keyUp',key:'Shift',code:'ShiftLeft',windowsVirtualKeyCode:16},s);
        await until(s,`window.shopActivity.active()`);
        await new Promise(r=>setTimeout(r,500));
        assert.ok(requests>before,route+' trusted input resumes feature refresh');
    }
    await idleCheck('/products');
    await navigate(s,'/login');
    await evaluate(s,`document.querySelector('input[name=username]').value='managerdemo';document.querySelector('input[name=password]').value='manager123';document.querySelector('input[name=username]').form.requestSubmit()`);
    await until(s,`location.pathname.includes('/admin')`);
    await idleCheck('/admin/dashboard');await idleCheck('/admin/chat');
    console.log('SERVERLESS_BROWSER_PASS catalog/chat, notifications, manager inbox/dashboard stop after idle and resume only on input');
} finally {for(const browserContextId of contexts) await send('Target.disposeBrowserContext',{browserContextId}).catch(()=>{});socket.close();}
