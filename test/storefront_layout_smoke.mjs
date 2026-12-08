import assert from 'node:assert/strict';
import fs from 'node:fs/promises';
import path from 'node:path';

const base = (process.argv[2] || 'http://127.0.0.1:18081/Webbanloa').replace(/\/$/, '');
const output = path.resolve('build/storefront-layout');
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


async function scroll(session, top) {
    await evaluate(session, `window.scrollTo({top: ${top}, behavior: 'instant'}); new Promise(resolve => requestAnimationFrame(() => requestAnimationFrame(resolve)))`);
}
try {
    const guest = await page();
    for (const width of [360, 390, 768, 1280, 1920]) {
        await viewport(guest, width);
        await navigate(guest, '/products');
        assert.ok(await evaluate(guest, 'document.querySelector(".catalog-layout") !== null'), 'catalog did not render at ' + width);
        assert.equal(await evaluate(guest, 'document.querySelectorAll(".header-links").length'), 0, 'redundant header navigation remains');
        assert.ok(await evaluate(guest, 'document.documentElement.scrollWidth <= innerWidth + 1'), 'page overflow ' + width);
        const headerGeometry = await evaluate(guest, `Array.from(document.querySelectorAll('.site-header .brand, .header-search, .account-nav')).every(element => {
            const rect = element.getBoundingClientRect();
            return rect.left >= 0 && rect.right <= innerWidth + 1 && rect.width > 0;
        })`);
        assert.ok(headerGeometry, 'header control exceeds viewport ' + width);
        assert.ok(await evaluate(guest, `(() => {
            const rectangles = Array.from(document.querySelectorAll('.site-header .brand, .header-search, .account-nav')).map(element => element.getBoundingClientRect());
            return rectangles.every((rect, index) => rectangles.slice(index + 1).every(other =>
                rect.right <= other.left + 1 || rect.left >= other.right - 1 || rect.bottom <= other.top + 1 || rect.top >= other.bottom - 1));
        })()`), 'header controls overlap ' + width);
        assert.equal(await evaluate(guest, 'document.querySelectorAll(".category-shortcuts a").length'), 5);
        assert.ok(await evaluate(guest, 'Array.from(document.querySelectorAll(".category-shortcuts img")).every(image => !image.src.includes("placeholder"))'), 'known category uses placeholder ' + width);
        assert.ok(await evaluate(guest, `Promise.all(Array.from(document.querySelectorAll('.category-shortcuts img')).map(image => image.decode().then(() => image.naturalWidth > 0))).then(values => values.length === 5 && values.every(Boolean))`), 'category images missing ' + width);
        if (width === 390) {
            await evaluate(guest, 'new Promise(resolve => requestAnimationFrame(() => requestAnimationFrame(resolve)))');
            assert.ok(await evaluate(guest, `(() => {
                const reset = document.querySelector('.filter-title a').getBoundingClientRect();
                const chat = document.querySelector('.support-launch').getBoundingClientRect();
                return reset.bottom <= chat.top || reset.top >= chat.bottom || reset.right <= chat.left || reset.left >= chat.right;
            })()`), 'chat covers filter reset');
        }
        if (width === 390 || width === 1280) await shot(guest, 'catalog-' + width);
        const layoutTop = await evaluate(guest, 'document.querySelector(".catalog-layout").getBoundingClientRect().top + scrollY');
        await scroll(guest, layoutTop + 200);
        if (width > 760) {
            assert.equal(await evaluate(guest, 'getComputedStyle(document.querySelector(".catalog-filters")).position'), 'sticky');
            assert.ok(await evaluate(guest, 'Math.abs(document.querySelector(".catalog-filters").getBoundingClientRect().top - 20) <= 2'), 'filter failed to stick ' + width);
            await scroll(guest, layoutTop + 600);
            assert.ok(await evaluate(guest, 'Math.abs(document.querySelector(".catalog-filters").getBoundingClientRect().top - 20) <= 2'), 'filter lost sticky position ' + width);
            if (width === 1280) {
                const image = await send('Page.captureScreenshot', { format: 'png', captureBeyondViewport: false }, guest);
                await fs.writeFile(path.join(output, 'sticky-desktop.png'), Buffer.from(image.data, 'base64'));
            }
            await scroll(guest, await evaluate(guest, 'document.documentElement.scrollHeight'));
            assert.ok(await evaluate(guest, 'document.querySelector(".catalog-filters").getBoundingClientRect().bottom <= document.querySelector(".site-footer").getBoundingClientRect().top + 1'), 'filter overlaps footer');
        } else {
            assert.notEqual(await evaluate(guest, 'getComputedStyle(document.querySelector(".catalog-filters")).position'), 'sticky');
        }
        console.log('PASS responsive header categories and filter scrolling ' + width);
    }
    await viewport(guest, 1280, 600);
    await navigate(guest, '/products');
    const top = await evaluate(guest, 'document.querySelector(".catalog-layout").getBoundingClientRect().top + scrollY');
    await scroll(guest, top + 300);
    assert.ok(await evaluate(guest, 'document.querySelector(".catalog-filters").getBoundingClientRect().height <= innerHeight - 39'), 'short viewport filter exceeds height');
    await evaluate(guest, 'const form = document.querySelector(".catalog-filters"); form.scrollTop = form.scrollHeight;');
    assert.ok(await evaluate(guest, `(() => {
        const form = document.querySelector('.catalog-filters').getBoundingClientRect();
        const last = document.querySelector('.stock-choice').getBoundingClientRect();
        return last.top >= form.top && last.bottom <= form.bottom;
    })()`), 'last filter unreachable in short viewport');
    console.log('PASS last filter remains reachable in short viewport');
    await viewport(guest, 1280);
    await navigate(guest, '/products');
    const categories = await evaluate(guest, `Array.from(document.querySelectorAll('.category-shortcuts a')).map(link => ({href: link.getAttribute('href'), name: new URL(link.href).searchParams.get('category_filter')}))`);
    for (const category of categories) {
        await navigate(guest, '/' + category.href);
        assert.equal(await evaluate(guest, 'document.querySelector("[name=category_filter]").value'), category.name);
        assert.equal(await evaluate(guest, 'new URL(document.querySelector(".category-shortcuts [aria-current=true]").href).searchParams.get("category_filter")'), category.name);
    }
    console.log('PASS every category opens matching selected catalog');
    await navigate(guest, '/products');
    const searchName = await evaluate(guest, 'document.querySelector(".product-item h3").textContent.trim()');
    await evaluate(guest, 'document.querySelector(".header-search input").value = ' + JSON.stringify(searchName) + '; document.querySelector(".header-search").requestSubmit()');
    await until(guest, 'new URLSearchParams(location.search).get("search_keyword") === ' + JSON.stringify(searchName) + ' && document.readyState === "complete"');
    assert.ok(await evaluate(guest, 'document.querySelectorAll(".product-item").length > 0'));
    console.log('PASS compact header search submits normally');
    const manager = await page();
    await navigate(manager, '/login');
    await evaluate(manager, 'document.querySelector("[name=username]").value = "managerdemo"; document.querySelector("[name=password]").value = "manager123"; document.querySelector(".login-form").requestSubmit()');
    await until(manager, 'location.pathname.endsWith("/admin") && document.readyState === "complete"');
    for (const width of [390, 1280]) {
        await viewport(manager, width);
        await navigate(manager, '/products');
        await evaluate(manager, 'document.querySelector(".account-dropdown").open = true');
        assert.ok(await evaluate(manager, '(() => { const r = document.querySelector(".account-options").getBoundingClientRect(); return r.left >= 0 && r.right <= innerWidth + 1; })()'), 'account menu exceeds viewport ' + width);
    }
    console.log('PASS account menu fits compact header on mobile and desktop');
    await viewport(guest,390);
    await navigate(guest,'/products');
    assert.ok(await evaluate(guest,'document.querySelector(".filter-toggle").getAttribute("aria-expanded")==="false" && document.querySelector("#brand-filter").getClientRects().length===0'));
    await evaluate(guest,'document.querySelector(".filter-toggle").click()');
    assert.ok(await evaluate(guest,'document.querySelector("#brand-filter").getClientRects().length>0'));
    await evaluate(guest,'document.querySelector(".filter-toggle").click();document.querySelector("#header-search").value="JBL";document.querySelector(".header-search").requestSubmit()');
    await until(guest,'location.search.includes("JBL") && document.querySelector("#catalog-results").getAttribute("aria-busy")!== "true"');
    assert.ok(await evaluate(guest,'document.querySelector(".product-item").getBoundingClientRect().top < innerHeight'));
    await evaluate(guest,'document.querySelector(".filter-reset").click()');
    await until(guest,'!new URL(location.href).searchParams.get("search_keyword")');
    assert.equal(await evaluate(guest,'document.querySelector("#header-search").value'), '');
    await navigate(guest,'/products?id=1');
    const stock=await evaluate(guest,'Number(document.querySelector("#detail-quantity").max)');
    await evaluate(guest,'document.querySelector("#detail-quantity").value='+stock+';document.querySelector("button[value=add]").click()');
    await until(guest,'Number(document.querySelector(".cart-count").textContent)==='+stock);
    await navigate(guest,'/products?action=cart');
    assert.ok(await evaluate(guest,`document.querySelector('[data-cart-step="1"]').disabled`));
    await evaluate(guest,`document.querySelector('[data-cart-step="-1"]').click()`);
    await until(guest,'Number(document.querySelector(".cart-count").textContent)==='+String(stock-1));
    const rejected=await evaluate(guest,`fetch('products',{method:'POST',headers:{Accept:'application/json'},body:new URLSearchParams({action:'update',id:'1',quantity:'${stock+1}',csrfToken:document.querySelector('#checkout-form [name=csrfToken]').value})}).then(async r=>({status:r.status,body:await r.json()}))`);
    assert.equal(rejected.status,409); assert.equal(rejected.body.stock,stock);
    console.log('PASS mobile filters search reset scroll and cart stock boundary with synchronized badge');
    console.log('STOREFRONT_LAYOUT_SMOKE_PASS');
} finally {
    for (const browserContextId of contexts) await send('Target.disposeBrowserContext', { browserContextId });
    socket.close();
}
