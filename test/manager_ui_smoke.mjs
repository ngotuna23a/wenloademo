import assert from 'node:assert/strict';
import fs from 'node:fs/promises';
import path from 'node:path';

const base = (process.argv[2] || 'http://127.0.0.1:18081/Webbanloa').replace(/\/$/, '');
const output = path.resolve('build/manager-ui');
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

const routes = [
    ['dashboard', '/admin/dashboard'],
    ['products', '/admin/products'],
    ['edit', '/admin/products?id=1'],
    ['new', '/admin/products?action=new'],
    ['orders', '/admin/orders'],
    ['stock', '/admin/stock'],
    ['chat', '/admin/chat']
];

const controlGeometry = `(() => {
    const visible = element => {
        const rect = element.getBoundingClientRect();
        return rect.width > 0 && rect.height > 0;
    };
    return Array.from(document.querySelectorAll('main input:not([type=hidden]):not([type=checkbox]), main select, main textarea'))
        .filter(visible)
        .flatMap(control => {
            const rect = control.getBoundingClientRect();
            const parent = control.closest('label') || control.parentElement;
            const bounds = parent.getBoundingClientRect();
            const problems = [];
            if (rect.left < bounds.left - 2 || rect.right > bounds.right + 2)
                problems.push((control.name || control.id) + ' exceeds its field');
            if (rect.left < -1 || rect.right > innerWidth + 1)
                problems.push((control.name || control.id) + ' exceeds viewport');
            return problems;
        });
})()`;

try {
    const manager = await page();
    await navigate(manager, '/login');
    await evaluate(manager, `
        document.querySelector('[name=username]').value = 'managerdemo';
        document.querySelector('[name=password]').value = 'manager123';
        document.querySelector('.login-form').requestSubmit();
    `);
    await until(manager, 'location.pathname.endsWith("/admin") && document.readyState === "complete"');
    await navigate(manager, '/admin/orders');
    const orderLink = await evaluate(manager, `(() => {
        const links = Array.from(document.querySelectorAll('.order-list-row'));
        const editable = links.find(link => ['PENDING', 'CONFIRMED', 'SHIPPING'].includes(link.querySelector('.order-status')?.dataset.status));
        return (editable || links[0])?.getAttribute('href') || '';
    })()`);
    if (orderLink) routes.push(['order-detail', orderLink.replace(new URL(base).pathname, '')]);

    for (const width of [360, 390, 768, 1280, 1440]) {
        await viewport(manager, width);
        for (const [name, route] of routes) {
            await navigate(manager, route);
            assert.ok(await evaluate(manager, 'document.querySelector("main h1") !== null'), name + ' missing content');
            assert.ok(await evaluate(manager, 'document.documentElement.scrollWidth <= innerWidth + 1'), name + ' page overflow at ' + width);
            assert.deepEqual(await evaluate(manager, controlGeometry), [], name + ' field containment at ' + width);
            const smallButtons = await evaluate(manager, `Array.from(document.querySelectorAll('main .button, main .image-order button'))
                .filter(button => button.getBoundingClientRect().width > 0)
                .filter(button => button.getBoundingClientRect().height < 43)
                .map(button => button.textContent.trim())`);
            assert.deepEqual(smallButtons, [], name + ' action target below 44px at ' + width);
            if (width === 390 || width === 1280) await shot(manager, name + '-' + width);
        }
        console.log('PASS ' + routes.length + ' manager screens fit viewport and field containers ' + width);
    }

    await viewport(manager, 1280);
    await navigate(manager, '/admin/products?id=1');
    assert.ok(await evaluate(manager, `Array.from(document.querySelectorAll('.edit-pair')).every(pair => {
        const controls = Array.from(pair.querySelectorAll('input, select')).filter(control => control.getBoundingClientRect().width > 0);
        if (controls.length < 2) return true;
        const first = controls[0].getBoundingClientRect();
        const second = controls[1].getBoundingClientRect();
        return Math.abs(first.left - second.left) < 2 || Math.abs(first.top - second.top) < 2;
    })`), 'paired form fields have uneven input baselines');

    const initialGallery = await evaluate(manager, 'document.querySelector("textarea[name=gallery]").value.split(/\\r?\\n/).filter(Boolean)');
    await evaluate(manager, 'document.querySelector("#add-asset").click()');
    const updatedGallery = await evaluate(manager, 'document.querySelector("textarea[name=gallery]").value.split(/\\r?\\n/).filter(Boolean)');
    assert.equal(updatedGallery.length, initialGallery.length + 1, 'add image did not update submitted gallery');
    assert.ok(await evaluate(manager, 'Promise.all(Array.from(document.querySelectorAll(".image-order img")).map(image => image.decode().then(() => image.naturalWidth > 0))).then(results => results.every(Boolean))'), 'gallery preview image failed to decode');
    await evaluate(manager, 'document.querySelector(".image-order li button[aria-label^=Xuống]").click()');
    const reordered = await evaluate(manager, 'document.querySelector("textarea[name=gallery]").value.split(/\\r?\\n/).filter(Boolean)');
    assert.equal(reordered[0], initialGallery[1], 'gallery reorder did not change cover');
    assert.equal(reordered[1], initialGallery[0], 'gallery reorder lost prior cover');
    console.log('PASS gallery add, decoded preview and reorder update submitted data');

    const originalTokens = await evaluate(manager, '({ version: document.querySelector("[name=version]").value, stock: document.querySelector("[name=originalStock]").value })');
    const oldLoads = loads.get(manager);
    const invalidForm = await evaluate(manager, `(() => {
        const form = document.querySelector('.edit-form');
        form.elements.name.value = '';
        const valid = form.checkValidity();
        form.requestSubmit();
        return valid;
    })()`);
    assert.equal(invalidForm, false);
    assert.equal(loads.get(manager), oldLoads, 'invalid form unexpectedly submitted');
    assert.deepEqual(await evaluate(manager, '({ version: document.querySelector("[name=version]").value, stock: document.querySelector("[name=originalStock]").value })'), originalTokens);
    console.log('PASS native validation keeps edit concurrency tokens and prevents submission');
    console.log('MANAGER_UI_SMOKE_PASS');
} finally {
    for (const browserContextId of contexts) await send('Target.disposeBrowserContext', { browserContextId });
    socket.close();
}
