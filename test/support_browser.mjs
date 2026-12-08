import assert from 'node:assert/strict';
import fs from 'node:fs/promises';
import path from 'node:path';
import { execFileSync } from 'node:child_process';

const base = 'http://127.0.0.1:18081/Webbanloa';
const output = path.resolve('build/support-ui');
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
let conversation = 0;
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
    const data = await send('Page.captureScreenshot', { format: 'png', captureBeyondViewport: true }, session);
    await fs.writeFile(path.join(output, name + '.png'), Buffer.from(data.data, 'base64'));
}
const body = '<script>window.chatXss = true</script> Tư vấn loa giúp tôi';
const reply = 'Chào bạn, cửa hàng có thể hỗ trợ bạn chọn loa.';
try {
    const guest = await page();
    await navigate(guest, '/products?id=1');
    for (const width of [360, 390, 768, 1280]) {
        await viewport(guest, width);
        await evaluate(guest, 'document.querySelector(".support-launch").click()');
        await until(guest, '!document.querySelector(".support-panel").hidden');
        assert.ok(await evaluate(guest, 'document.documentElement.scrollWidth <= innerWidth + 1'), 'page overflow ' + width);
        assert.ok(await evaluate(guest, '(() => { const r = document.querySelector(".support-panel").getBoundingClientRect(); return r.left >= 0 && r.right <= innerWidth && r.top >= 0 && r.bottom <= innerHeight; })()'), 'chat panel exceeds viewport ' + width);
        await shot(guest, 'chat-' + width);
        await send('Input.dispatchKeyEvent', { type: 'keyDown', key: 'Escape', windowsVirtualKeyCode: 27 }, guest);
        await until(guest, 'document.querySelector(".support-panel").hidden');
        await evaluate(guest, 'document.querySelector(".support-launch").click()');
        await until(guest, '!document.querySelector(".support-panel").hidden');
        await evaluate(guest, 'document.querySelector("[data-support-close]").click()');
        console.log('PASS chat fits viewport and opens from launcher ' + width);
    }
    await viewport(guest, 390);
    await evaluate(guest, 'document.querySelector(".support-launch").click()');
    await evaluate(guest, 'document.querySelector("#support-message").value = ' + JSON.stringify(body) + '; document.querySelector(".support-compose").requestSubmit()');
    await until(guest, 'Array.from(document.querySelectorAll(".support-message p")).some(p => p.textContent === ' + JSON.stringify(body) + ')');
    assert.equal(await evaluate(guest, 'Boolean(window.chatXss)'), false);
    conversation = await evaluate(guest, 'fetch(document.querySelector("[data-support]").dataset.endpoint).then(r => r.json()).then(data => data.conversation)');
    assert.ok(Number.isSafeInteger(conversation) && conversation > 0);
    await evaluate(guest, 'document.querySelector("[data-support-close]").click(); document.querySelector(".support-launch").click()');
    await until(guest, 'document.querySelectorAll(".support-message").length === 1');
    console.log('PASS guest sends safe text and reopens history');
    await evaluate(guest, 'document.querySelector("[data-support-close]").click()');

    const manager = await page();
    await viewport(manager, 1280);
    await navigate(manager, '/login');
    assert.equal(await evaluate(manager, 'document.body.textContent.includes("Tiếp tục xem sản phẩm")'), false);
    await evaluate(manager, 'document.querySelector("[name=username]").value="managerdemo"; document.querySelector("[name=password]").value="manager123"; document.querySelector(".login-form").requestSubmit()');
    await until(manager, 'location.pathname.endsWith("/admin") && document.readyState === "complete"');
    await navigate(manager, '/admin/chat');
    await evaluate(manager, 'Array.from(document.querySelectorAll("[data-support-contact]")).find(button => Number(button.dataset.supportContact) === ' + conversation + ').click()');
    await until(manager, 'document.querySelectorAll(".support-message").length === 1');
    assert.equal(await evaluate(manager, 'Boolean(window.chatXss)'), false);
    await evaluate(manager, 'document.querySelector(".support-compose textarea").value = ' + JSON.stringify(reply) + '; document.querySelector(".support-compose").requestSubmit()');
    await until(manager, 'document.querySelectorAll(".support-message").length === 2');
    await shot(manager, 'manager-chat-desktop');
    await viewport(manager, 390);
    assert.ok(await evaluate(manager, 'document.documentElement.scrollWidth <= innerWidth + 1'));
    await shot(manager, 'manager-chat-mobile');
    await send('Page.bringToFront', {}, guest);
    await until(guest, '!document.querySelector("[data-support-unread]").hidden && document.querySelector("[data-support-unread]").textContent === "1"');
    assert.equal(await evaluate(guest, 'fetch("support?summary=1").then(r=>r.json()).then(data=>data.unread)'), 1);
    await navigate(guest, '/products?id=1');
    await until(guest, '!document.querySelector("[data-support-unread]").hidden');
    await evaluate(guest, 'document.querySelector(".support-launch").click()');
    await until(guest, 'Array.from(document.querySelectorAll(".support-message p")).some(p => p.textContent === ' + JSON.stringify(reply) + ')');
    await until(guest, 'document.querySelector("[data-support-unread]").hidden');
    await shot(guest, 'guest-reply-mobile');
    console.log('PASS independent manager reply reaches guest through polling and both render safe text');

    await evaluate(guest, 'document.querySelector("[data-support-close]").click(); document.querySelector("[name=action][value=buy]").scrollIntoView({block:"center"})');
    assert.ok(await evaluate(guest, '(() => { const b=document.querySelector("[name=action][value=buy]").getBoundingClientRect(); const l=document.querySelector(".support-launch").getBoundingClientRect(); return b.bottom <= l.top || b.top >= l.bottom || b.right <= l.left || b.left >= l.right; })()'), 'launcher overlaps buy now');
    await shot(guest, 'buy-buttons-mobile');
    await evaluate(guest, 'document.querySelector("[name=action][value=buy]").click()');
    await until(guest, 'location.pathname.endsWith("/login") && location.search.includes("next=checkout") && document.readyState === "complete"');
    assert.equal(await evaluate(guest, 'document.body.textContent.includes("Tiếp tục xem sản phẩm")'), false);
    await shot(guest, 'login-mobile');
    await evaluate(guest, 'document.querySelector("[name=username]").value="customerdemo"; document.querySelector("[name=password]").value="customer123"; document.querySelector(".login-form").requestSubmit()');
    await until(guest, 'location.pathname.endsWith("/checkout") && document.readyState === "complete"');
    assert.ok(await evaluate(guest, 'document.querySelector(".order-recap").textContent.includes("Số lượng 1")'));
    assert.equal(await evaluate(guest, 'document.querySelectorAll(".order-recap .order-row small").length'), 1);
    await shot(guest, 'direct-checkout-mobile');
    console.log('PASS mobile buy now resumes exact selection after normal login');
    console.log('SUPPORT_BROWSER_PASS');
} finally {
    if (conversation) execFileSync('C:/xampp/mysql/bin/mysql.exe', ['--no-defaults', '--protocol=TCP', '--host=127.0.0.1', '--port=13316', '--user=root', 'webloa_redesign_verify', '-e', 'DELETE FROM support_conversations WHERE id=' + conversation + ' AND customer_id IS NULL']);
    for (const browserContextId of contexts) await send('Target.disposeBrowserContext', { browserContextId });
    socket.close();
}
