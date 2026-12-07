import assert from 'node:assert/strict';
import fs from 'node:fs/promises';
import path from 'node:path';

const base = (process.argv.slice(2).find(argument => !argument.startsWith('--'))
    || 'http://127.0.0.1:18081/Webbanloa').replace(/\/$/, '');
const output = path.resolve('build/hero-storefront');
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



const activeSlide = "Array.from(document.querySelectorAll('[data-hero-slide]')).findIndex(slide => !slide.hidden)";
const delay = milliseconds => new Promise(resolve => setTimeout(resolve, milliseconds));
try {
    const guest = await page();
    await send('Emulation.setEmulatedMedia', { features: [{name:'prefers-reduced-motion',value:'no-preference'}]}, guest);
    for (const width of [360, 390, 768, 1280]) {
        await viewport(guest, width);
        await navigate(guest, '/products');
        assert.ok(await evaluate(guest, 'document.querySelector("[data-hero]") !== null'), 'hero unavailable at ' + width);
        assert.equal(await evaluate(guest, 'document.querySelectorAll("[data-hero-slide]").length'), 3);
        assert.ok(await evaluate(guest, 'document.documentElement.scrollWidth <= innerWidth + 1'), 'page overflow at ' + width);
        assert.equal(await evaluate(guest, 'document.querySelectorAll("[data-hero-slide]:not([hidden])").length'), 1);
        assert.ok(await evaluate(guest, `Array.from(document.querySelectorAll('[data-hero-index], [data-hero-toggle], .header-cart, .filter-title a')).every(button => {
            const rect = button.getBoundingClientRect();
            return rect.width >= 44 && rect.height >= 44;
        })`), 'hero/cart/reset target smaller than 44px at ' + width);
        const cartBackground = await evaluate(guest, 'getComputedStyle(document.querySelector(".header-cart")).backgroundColor');
        assert.notEqual(cartBackground, 'rgba(0, 0, 0, 0)', 'cart lacks visible background');
        assert.ok(await evaluate(guest, `Promise.all(Array.from(document.querySelectorAll('[data-hero-slide] img')).map(async image => {
            image.loading = 'eager';
            await image.decode();
            const canvas = document.createElement('canvas');
            canvas.width = image.naturalWidth; canvas.height = image.naturalHeight;
            const context = canvas.getContext('2d'); context.drawImage(image, 0, 0);
            return context.getImageData(0, 0, 1, 1).data[3] === 0;
        })).then(results => results.length === 3 && results.every(Boolean))`), 'hero images are not transparent cutouts');
        for (let index = 0; index < 3; index++) {
            await evaluate(guest, `document.querySelector('[data-hero-index="${index}"]').click()`);
            assert.equal(await evaluate(guest, activeSlide), index);
            assert.equal(await evaluate(guest, `document.querySelector('[data-hero-index="${index}"]').getAttribute('aria-pressed')`), 'true');
            const link = await evaluate(guest, `document.querySelectorAll('[data-hero-slide]')[${index}].getAttribute('href')`);
            assert.ok(new URL(link, base + '/products').searchParams.get('id'), 'slide product link missing');
            assert.ok(await evaluate(guest, `document.querySelectorAll('[data-hero-slide]')[${index}].textContent.trim().length > 10`), 'slide caption missing');
        }
        const headphone = await evaluate(guest, `Array.from(document.querySelectorAll('.category-shortcuts a')).find(link => new URL(link.href).searchParams.get('category_filter').toLowerCase() === 'tai nghe').querySelector('img').getAttribute('src')`);
        assert.equal(headphone, 'images/product-12.webp');
        if (width === 390 || width === 1280) await shot(guest, 'hero-' + width);
        console.log('PASS hero cutouts controls cart and reset layout ' + width);
    }
    if (!process.argv.includes('--filters-only')) {
        await viewport(guest, 1280);
        await navigate(guest, '/products');
        await send('Page.bringToFront', {}, guest);
        await send('Input.dispatchMouseEvent', { type: 'mouseMoved', x: 4, y: 850 }, guest);
        const beforeAuto = await evaluate(guest, activeSlide);
        await until(guest, activeSlide + ' !== ' + beforeAuto);
        console.log('PASS hero automatically advances after 5 seconds');
        await evaluate(guest, 'document.querySelector("[data-hero-toggle]").click()');
        const paused = await evaluate(guest, activeSlide);
        await delay(5500);
        assert.equal(await evaluate(guest, activeSlide), paused, 'explicit pause allowed rotation');
        await evaluate(guest, 'document.querySelector("[data-hero-toggle]").click()');
        const focusedIndex = await evaluate(guest, activeSlide);
        await evaluate(guest, 'document.querySelector("[data-hero-index]").focus()');
        await delay(5500);
        assert.equal(await evaluate(guest, activeSlide), focusedIndex, 'focused hero allowed rotation');
        await evaluate(guest, 'document.activeElement.blur()');
        const hoverIndex = await evaluate(guest, activeSlide);
        const heroPosition = await evaluate(guest, '(() => { const r=document.querySelector("[data-hero]").getBoundingClientRect(); return {x:r.left+r.width/2,y:r.top+40}; })()');
        await send('Input.dispatchMouseEvent', {type:'mouseMoved', ...heroPosition}, guest);
        await delay(5500);
        assert.equal(await evaluate(guest, activeSlide), hoverIndex, 'hover allowed rotation');
        await send('Input.dispatchMouseEvent', {type:'mouseMoved', x:4,y:850}, guest);
        console.log('PASS explicit pause focus and hover suspend automatic rotation');
        const other = await page(pageContexts.get(guest));
        await navigate(other, '/products'); await send('Page.bringToFront', {}, other);
        await until(guest, 'document.hidden');
        const hiddenIndex = await evaluate(guest, activeSlide);
        await delay(5500);
        assert.equal(await evaluate(guest, activeSlide), hiddenIndex, 'hidden tab rotated');
        await send('Page.bringToFront', {}, guest);
        await until(guest, '!document.hidden');
        console.log('PASS hidden tab suspends automatic rotation');

        await send('Emulation.setEmulatedMedia', { features: [{name:'prefers-reduced-motion',value:'reduce'}]}, guest);
        await navigate(guest, '/products');
        const reducedIndex = await evaluate(guest, activeSlide);
        await delay(5500);
        assert.equal(await evaluate(guest, activeSlide), reducedIndex, 'reduced motion auto rotated');
        await evaluate(guest, 'document.querySelectorAll("[data-hero-index]")[1].click()');
        assert.equal(await evaluate(guest, activeSlide), 1);
        console.log('PASS reduced motion pauses auto and manual selection works');
        await send('Emulation.setEmulatedMedia', { features: [{name:'prefers-reduced-motion',value:'no-preference'}]}, guest);
    }

    const categories = await evaluate(guest, 'Array.from(document.querySelectorAll(".category-shortcuts a"), link=>({href:link.getAttribute("href"),name:new URL(link.href).searchParams.get("category_filter")}))');
    for (const category of categories) {
        await navigate(guest, '/' + category.href);
        assert.ok(await evaluate(guest, 'document.querySelector("[data-hero]") !== null'));
        assert.equal(await evaluate(guest, 'document.querySelector("[name=category_filter]").value'), category.name);
        assert.ok(await evaluate(guest, 'document.querySelector(".active-filters > a:last-child").getBoundingClientRect().height >=44'));
    }
    console.log('PASS all category GET entries preserve shop introduction');
    await navigate(guest, '/products');
    const beforeCategoryLoads = loads.get(guest) || 0;
    await evaluate(guest, `
        window.categoryHeroOriginal = document.querySelector('[data-hero]');
        document.querySelector('[data-hero-toggle]').click();
        document.querySelectorAll('[data-hero-index]')[1].click();
        document.querySelector('.category-shortcuts a').click();
    `);
    await until(guest, 'Boolean(new URLSearchParams(location.search).get("category_filter")) && document.querySelector(".category-shortcuts [aria-current=true]") !== null');
    assert.equal(loads.get(guest) || 0, beforeCategoryLoads, 'category selection reloaded the page');
    assert.ok(await evaluate(guest, 'document.querySelector("[data-hero]") === window.categoryHeroOriginal'));
    assert.equal(await evaluate(guest, activeSlide), 1);
    assert.equal(await evaluate(guest, 'document.querySelector("[data-hero-toggle]").getAttribute("aria-pressed")'), 'true');
    await evaluate(guest, 'document.querySelector(".filter-title a").click()');
    await until(guest, '!new URLSearchParams(location.search).get("category_filter") && document.querySelector("[name=category_filter]").value === ""');
    assert.equal(loads.get(guest) || 0, beforeCategoryLoads, 'filter title reset reloaded the page');
    assert.ok(await evaluate(guest, 'document.querySelector("[data-hero]") === window.categoryHeroOriginal'));
    assert.equal(await evaluate(guest, activeSlide), 1);
    assert.equal(await evaluate(guest, 'document.querySelector("[data-hero-toggle]").getAttribute("aria-pressed")'), 'true');
    console.log('PASS category click and title reset keep hero node slide and pause without reload');
    await navigate(guest, '/products');
    await evaluate(guest, `
        window.heroOriginal = document.querySelector('[data-hero]');
        document.querySelector('[data-hero-toggle]').click();
        document.querySelectorAll('[data-hero-index]')[1].click();
        const input = document.querySelector('#catalog-search');
        input.value = 'nothing_matches_hero_review';
        input.dispatchEvent(new Event('input', {bubbles: true}));
    `);
    await until(guest, 'location.search.includes("nothing_matches_hero_review") && document.querySelector("#catalog-results .empty-state") !== null');
    assert.ok(await evaluate(guest, 'document.querySelector("[data-hero]") === window.heroOriginal'));
    assert.equal(await evaluate(guest, activeSlide), 1);
    await evaluate(guest, 'document.querySelector(".active-filters > a:last-child").click()');
    await until(guest, 'document.querySelectorAll(".product-item").length > 0 && !location.search.includes("nothing_matches_hero_review")');
    assert.ok(await evaluate(guest, 'document.querySelector("[data-hero]") === window.heroOriginal'));
    assert.equal(await evaluate(guest, activeSlide), 1);
    await delay(5500);
    assert.equal(await evaluate(guest, activeSlide), 1, 'AJAX reset lost user pause state');
    console.log('PASS empty results and AJAX reset preserve hero node selected slide and pause state');
    console.log('HERO_STOREFRONT_SMOKE_PASS');
} finally {
    for (const browserContextId of contexts) await send('Target.disposeBrowserContext', {browserContextId});
    socket.close();
}
