import assert from 'node:assert/strict';
import fs from 'node:fs/promises';
import path from 'node:path';

const base = (process.argv[2] || 'http://127.0.0.1:18080/Webbanloa').replace(/\/$/, '');
const debugAddress = 'http://127.0.0.1:19222';
const output = path.resolve(process.env.SHOP_SCREENSHOTS || 'docs/screenshots');
const version = await fetch(debugAddress + '/json/version').then(response => response.json());
const socket = new WebSocket(version.webSocketDebuggerUrl);
await new Promise((resolve, reject) => {
    socket.addEventListener('open', resolve, { once: true });
    socket.addEventListener('error', reject, { once: true });
});
let sequence = 0;
let sessionId;
let browserContextId;
let pageLoads = 0;
const pending = new Map();
socket.addEventListener('message', event => {
    const message = JSON.parse(event.data);
    if (message.method === 'Page.loadEventFired' && message.sessionId === sessionId) pageLoads++;
    if (!message.id) return;
    const request = pending.get(message.id);
    if (!request) return;
    pending.delete(message.id);
    clearTimeout(request.timeout);
    if (message.error) request.reject(new Error(message.error.message));
    else request.resolve(message.result);
});
function send(method, params = {}, session = sessionId) {
    return new Promise((resolve, reject) => {
        const id = ++sequence;
        const timeout = setTimeout(() => {
            pending.delete(id);
            reject(new Error('CDP timeout: ' + method));
        }, 20000);
        pending.set(id, { resolve, reject, timeout });
        socket.send(JSON.stringify({ id, method, params, ...(session ? { sessionId: session } : {}) }));
    });
}
async function evaluate(expression) {
    const result = await send('Runtime.evaluate', { expression, returnByValue: true, awaitPromise: true });
    if (result.exceptionDetails) throw new Error(result.exceptionDetails.text + ' ' + result.exceptionDetails.exception?.description);
    return result.result.value;
}
async function until(expression) {
    const deadline = Date.now() + 15000;
    while (Date.now() < deadline) {
        if (await evaluate(expression)) return;
        await new Promise(resolve => setTimeout(resolve, 100));
    }
    throw new Error('Browser condition timed out: ' + expression);
}
async function navigate(route) {
    const previousLoads = pageLoads;
    await send('Page.navigate', { url: base + route });
    await waitForLoad(previousLoads);
    await until('document.readyState === "complete" && location.href.startsWith(' + JSON.stringify(base + route) + ')');
}
async function waitForLoad(previousLoads) {
    const deadline = Date.now() + 15000;
    while (pageLoads === previousLoads && Date.now() < deadline) {
        await new Promise(resolve => setTimeout(resolve, 100));
    }
    assert.ok(pageLoads > previousLoads, 'page load event not received');
}
async function viewport(width) {
    await send('Emulation.setDeviceMetricsOverride', { width, height: 1000, deviceScaleFactor: 1, mobile: width < 768 });
}
async function screenshot(name) {
    await evaluate('Promise.all(Array.from(document.images).map(image => { image.loading = "eager"; return image.decode().catch(() => {}); }))');
    const shot = await send('Page.captureScreenshot', { format: 'png', captureBeyondViewport: true });
    await fs.mkdir(output, { recursive: true });
    await fs.writeFile(path.join(output, name + '.png'), Buffer.from(shot.data, 'base64'));
}
function pass(name) { console.log('PASS ' + name); }
try {
    ({ browserContextId } = await send('Target.createBrowserContext', {}, null));
    const target = await send('Target.createTarget', { url: 'about:blank', browserContextId }, null);
    ({ sessionId } = await send('Target.attachToTarget', { targetId: target.targetId, flatten: true }, null));
    await send('Page.enable');
    await send('Runtime.enable');
    for (const width of [360, 390, 768, 1280]) {
        await viewport(width);
        await navigate('/products');
        assert.equal(await evaluate('document.querySelectorAll(".product-item").length'), 12);
        assert.ok(await evaluate('document.documentElement.scrollWidth <= innerWidth + 1'), 'catalog horizontal overflow at ' + width);
        pass('catalog fits viewport ' + width);
        if (width === 1280) await screenshot('catalog-desktop');
        if (width === 390) await screenshot('catalog-mobile');
    }
    await evaluate('Promise.all(Array.from(document.images).map(image => { image.loading = "eager"; return image.decode().catch(() => {}); }))');
    assert.equal(await evaluate('Array.from(document.images).filter(image => !image.complete || image.naturalWidth === 0).length'), 0);
    const placeholders = await evaluate('Array.from(document.querySelectorAll(".product-item")).filter(card => card.querySelector("img").currentSrc.includes("placeholder")).map(card => card.querySelector("h3").innerText)');
    assert.deepEqual(placeholders, [], 'catalog contains fallback product images');
    assert.equal(await evaluate('document.body.innerText.includes("TÃ") || document.body.innerText.includes("Giá»")'), false, 'shared fragments contain mojibake');
    pass('catalog images load in real browser');
    const initialIDs = await evaluate('Array.from(document.querySelectorAll(".product-item h3 a"), link => new URL(link.href).searchParams.get("id"))');
    await evaluate("document.querySelector('.catalog-pager [rel=next]').click()");
    await until("location.search.includes('page=2') && !document.querySelector('#catalog-results').hasAttribute('aria-busy')");
    const nextIDs = await evaluate('Array.from(document.querySelectorAll(".product-item h3 a"), link => new URL(link.href).searchParams.get("id"))');
    assert.ok(nextIDs.length > 0 && nextIDs.every(id => !initialIDs.includes(id)), 'pages contain distinct products');
    await evaluate("document.querySelector('.catalog-pager [rel=prev]').click()");
    await until("document.querySelectorAll('.product-item').length === 12");
    pass('catalog pagination works in both directions');
    await evaluate("const brand = document.querySelector('#brand-filter'); brand.value = 'JBL'; brand.dispatchEvent(new Event('change', {bubbles:true}))");
    await until("location.search.includes('brand_filter=JBL') && !document.querySelector('#catalog-results').hasAttribute('aria-busy')");
    const brandCount = await evaluate('document.querySelectorAll(".product-item").length');
    assert.ok(brandCount > 0);
    assert.ok(await evaluate('Array.from(document.querySelectorAll(".product-meta")).every(meta => meta.textContent.includes("JBL"))'));
    await evaluate("const search = document.querySelector('#catalog-search'); search.focus(); search.value = 'Flip'; search.dispatchEvent(new Event('input', {bubbles:true}))");
    await until("document.querySelectorAll('.product-item').length === 1 && document.activeElement.id === 'catalog-search'");
    await evaluate("document.querySelector('.filter-chip').click()");
    await until('document.querySelectorAll(".product-item").length === ' + brandCount);
    assert.equal(await evaluate(`(() => {
        const price = document.querySelector('.product-item .price');
        price.scrollIntoView({behavior:'instant', block:'center'});
        const box = price.getBoundingClientRect();
        return !!document.elementFromPoint(box.x + 3, box.y + 3).closest('a[href*="id="]');
    })()`), true, 'price must open the product');
    pass('instant filters, search focus, removable chip and full-card link');
    await navigate('/products?brand_filter=JBL&sort_order=asc');
    const firstLink = await evaluate('document.querySelector(".product-item a").getAttribute("href")');
    assert.ok(firstLink, 'filtered detail link missing');
    await navigate('/' + firstLink);
    assert.ok((await evaluate('document.body.innerText')).includes('JBL'));
    for (const width of [360, 390, 768, 1280]) {
        await viewport(width);
        assert.ok(await evaluate('document.documentElement.scrollWidth <= innerWidth + 1'), 'detail horizontal overflow at ' + width);
        pass('detail fits viewport ' + width);
    }
    await screenshot('detail-desktop');
    const thumbnails = '[data-gallery-thumb]';
    assert.equal(await evaluate(`document.querySelectorAll('${thumbnails}').length`), 3);
    assert.ok(await evaluate("document.querySelectorAll('.detail-specs dl dt').length >= 3"));
    await evaluate(`document.querySelectorAll('${thumbnails}')[1].click()`);
    await until("document.querySelector('.gallery-zoom img').src === document.querySelectorAll('[data-gallery-thumb]')[1].href");
    await evaluate("document.querySelector('.gallery-zoom').click()");
    assert.ok(await evaluate("document.querySelector('.gallery-dialog').open"));
    await evaluate("document.querySelector('[data-next]').click()");
    await until("document.querySelector('.gallery-dialog > img').decode().then(() => document.querySelector('[data-gallery-count]').textContent === '3 / 3')");
    await send('Input.dispatchKeyEvent', { type: 'keyDown', key: 'Escape', windowsVirtualKeyCode: 27 });
    await send('Input.dispatchKeyEvent', { type: 'keyUp', key: 'Escape', windowsVirtualKeyCode: 27 });
    await until("!document.querySelector('.gallery-dialog').open");
    await evaluate(`document.querySelectorAll('${thumbnails}')[0].click()`);
    pass('gallery thumbnails, full-size navigation, keyboard close and specifications');
    assert.ok(await evaluate('Array.from(document.links).some(link => link.getAttribute("href").includes("brand_filter=JBL"))'), 'return URL lost filters');
    await send('Emulation.setScriptExecutionDisabled', { value: true });
    const fallbackLoads = pageLoads;
    await evaluate('document.querySelector(".add-to-cart-btn").click()');
    await waitForLoad(fallbackLoads);
    assert.equal(await evaluate('getComputedStyle(document.querySelector(".cart-toast")).visibility'), 'visible');
    await new Promise(resolve => setTimeout(resolve, 2200));
    assert.equal(await evaluate('getComputedStyle(document.querySelector(".cart-toast")).visibility'), 'hidden', 'native POST toast did not expire without JavaScript');
    await send('Emulation.setScriptExecutionDisabled', { value: false });
    await navigate('/' + firstLink);
    assert.equal(await evaluate('document.querySelector(".cart-toast").hidden'), true, 'refresh repeated an already consumed flash');
    pass('native POST toast expires through CSS and does not reappear on reload');
    const previousLoads = pageLoads;
    const previousCartCount = await evaluate('Number(document.querySelector(".cart-count").textContent)');
    await evaluate('document.querySelector(".add-to-cart-btn").click()');
    await until('document.querySelector(".cart-toast").hidden === false');
    assert.equal(pageLoads, previousLoads, 'adding to cart navigated away');
    assert.equal(await evaluate('Number(document.querySelector(".cart-count").textContent)'), previousCartCount + 1);
    await new Promise(resolve => setTimeout(resolve, 1100));
    await evaluate('document.querySelector(".add-to-cart-btn").click()');
    await until('Number(document.querySelector(".cart-count").textContent) === ' + (previousCartCount + 2));
    await new Promise(resolve => setTimeout(resolve, 1100));
    assert.equal(await evaluate('document.querySelector(".cart-toast").hidden'), false, 'another successful add did not restart toast expiry');
    await until('document.querySelector(".cart-toast").hidden === true');
    pass('AJAX toast expires two seconds after the most recent add');
    await navigate('/products?action=cart');
    await until('document.querySelector("input[name^=quantity_]") !== null');
    const beforeQuantity = await evaluate('Number(document.querySelector("input[name^=quantity_]").value)');
    await evaluate('window.originalFetch = window.fetch; window.fetch = (...args) => new Promise(resolve => { window.releaseUpdate = () => resolve(window.originalFetch(...args)); }); Array.from(document.querySelectorAll("[data-cart-step]")).find(button => button.dataset.cartStep === "1").click()');
    await until('typeof window.releaseUpdate === "function"');
    assert.equal(await evaluate('document.querySelector(".checkout-button").disabled'), true);
    await evaluate('(() => { const box = document.querySelector("[name=selected_items]"); box.checked = false; box.dispatchEvent(new Event("change", { bubbles: true })); box.checked = true; box.dispatchEvent(new Event("change", { bubbles: true })); })()');
    assert.equal(await evaluate('document.querySelector(".checkout-button").disabled'), true);
    assert.equal(await evaluate('Number(document.querySelector("input[name^=quantity_]").value)'), beforeQuantity);
    await evaluate('window.releaseUpdate()');
    await until('Number(document.querySelector("input[name^=quantity_]").value) === ' + (beforeQuantity + 1));
    await evaluate('window.fetch = window.originalFetch');
    pass('quantity update persists through JSON and pending lock survives checkbox changes');
    await navigate('/products?action=cart');
    assert.equal(await evaluate('Number(document.querySelector("input[name^=quantity_]").value)'), beforeQuantity + 1);
    await evaluate('(() => { const all = document.querySelector("#select-all"); all.checked = false; all.dispatchEvent(new Event("change", { bubbles: true })); })()');
    assert.equal(await evaluate('document.querySelector(".checkout-button").disabled'), true);
    await evaluate('(() => { const all = document.querySelector("#select-all"); all.checked = true; all.dispatchEvent(new Event("change", { bubbles: true })); })()');
    assert.equal(await evaluate('document.querySelector(".checkout-button").disabled'), false);
    pass('server quantity survives reload and select-all controls checkout');
    for (const width of [360, 390, 768, 1280]) {
        await viewport(width);
        assert.ok(await evaluate('document.documentElement.scrollWidth <= innerWidth + 1'), 'cart horizontal overflow at ' + width);
        pass('cart fits viewport ' + width);
        if (width === 390) await screenshot('cart-mobile');
    }
    if (process.argv.includes('--disposable-commerce')) {
        const {testOrderJourney} = await import('./browser_orders.mjs');
        await testOrderJourney({base, evaluate, until, navigate, viewport, screenshot, send});
        await navigate('/admin');
        assert.ok((await evaluate('document.querySelector("h1").innerText')).includes('chưa có quyền'));
        assert.ok(await evaluate('document.documentElement.scrollWidth <= innerWidth + 1'), 'access error layout overflows mobile');
        await screenshot('access-error-mobile');
        pass('access error uses the shared responsive navigation and recovery actions');
    }
    console.log('BROWSER_SMOKE_PASS');
} finally {
    if (browserContextId) await send('Target.disposeBrowserContext', { browserContextId }, null);
    socket.close();
}
