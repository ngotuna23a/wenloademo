import assert from 'node:assert/strict';
import fs from 'node:fs/promises';
import path from 'node:path';

const base = (process.argv[2] || 'http://127.0.0.1:18081/Webbanloa').replace(/\/$/, '');
const output = path.resolve('docs/screenshots/customer-refinement/after');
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


const widths = [360,390,768,1024,1280,1440,1920];
const matrix=[];
async function checkLayout(s,route) {
    await navigate(s,route);
    assert.ok(await evaluate(s, '!document.title.includes("HTTP Status")'),route+' HTTP error');
    for(const width of widths) {
        await viewport(s,width);
        await evaluate(s,'new Promise(r=>requestAnimationFrame(()=>requestAnimationFrame(r)))');
        assert.ok(await evaluate(s,'document.documentElement.scrollWidth<=innerWidth+1'),route+' overflow '+width);
        assert.ok(await evaluate(s,`Array.from(document.querySelectorAll('main input, main select, main textarea')).filter(e=>e.type!=='hidden' && e.getClientRects().length).every(e=>{const b=e.getBoundingClientRect();return b.left>=-1 && b.right<=innerWidth+1})`),route+' clipped field '+width);
        matrix.push({route,width,result:'PASS'});
        if([390,1280].includes(width) && ['/products','/products?id=1'].includes(route)) await shot(s,(route.includes('id=')?'detail':'catalog')+'-'+width);
    }
}
try {
    const s=await page();
    for(const route of ['/products','/products?id=1','/login','/register']) await checkLayout(s,route);
    await navigate(s,'/products');
    assert.equal(await evaluate(s,'document.querySelectorAll("input[type=search]").length'),1);
    assert.equal(await evaluate(s,'document.querySelector("#sort-filter").value'),'featured');
    assert.ok(await evaluate(s,'Array.from(document.querySelectorAll(".catalog-stock")).every(e=>!e.textContent.includes("Đã bán 0")&&!e.textContent.includes("trong kho"))'));
    await evaluate(s,`document.querySelector('#header-search').value='JBL'; document.querySelector('.header-search').requestSubmit()`);
    await until(s, 'location.search.includes("JBL")&&!document.querySelector("#catalog-results").hasAttribute("aria-busy")');
    await evaluate(s,`document.querySelector('#sort-filter').value='asc';document.querySelector('#sort-filter').dispatchEvent(new Event('change',{bubbles:true}))`);
    await until(s,'location.search.includes("sort_order=asc")');
    await evaluate(s,`document.querySelector('.category-shortcuts a').click()`);
    await until(s,'location.search.includes("category_filter")&&!document.querySelector("#catalog-results").hasAttribute("aria-busy")');
    assert.equal(await evaluate(s,'new URL(location.href).searchParams.get("search_keyword")'),'JBL');
    await evaluate(s,'history.back()');
    await until(s,'!new URL(location.href).searchParams.get("category_filter")&&!document.querySelector("#catalog-results").hasAttribute("aria-busy")');
    assert.equal(await evaluate(s,'document.querySelector("#sort-filter").value'),'asc');
    await navigate(s,'/products?search_keyword=refinement-no-results-98765');
    assert.ok(await evaluate(s,'!!document.querySelector(".empty-state")'));
    await send('Emulation.setScriptExecutionDisabled',{value:true},s);
    await navigate(s,'/products?brand_filter=JBL&min_price=100&sort_order=asc');
    await evaluate(s, `document.querySelector('#header-search').value='Loa';document.querySelector('.header-search').requestSubmit()`);
    await until(s,'location.search.includes("search_keyword=Loa")');
    assert.ok(await evaluate(s,'location.search.includes("brand_filter=JBL")&&location.search.includes("min_price=100")&&location.search.includes("sort_order=asc")'));
    await send('Emulation.setScriptExecutionDisabled',{value:false},s);
    await navigate(s,'/products');
    await evaluate(s, `window.fetch=()=>Promise.reject(new Error('QA offline fetch'));document.querySelector('#brand-filter').value='JBL';document.querySelector('#brand-filter').dispatchEvent(new Event('change',{bubbles:true}))`);
    await until(s,'location.search.includes("brand_filter=JBL")&&document.querySelector("#brand-filter").value==="JBL"');
    console.log('PASS native search keeps filters without JS and failed AJAX recovers through full navigation');
    await navigate(s,'/login');
    await evaluate(s,`document.querySelector('[name=username]').value='customerdemo';document.querySelector('[name=password]').value='customer123';document.querySelector('.login-form button[type=submit]').click()`);
    await until(s,'!location.pathname.endsWith("/login")&&document.querySelector(".account-dropdown")');
    for(const route of ['/profile','/orders','/products?action=cart']) await checkLayout(s,route);
    await navigate(s,'/orders');
    const orderLink=await evaluate(s,'document.querySelector(".order-list-row")?.getAttribute("href")');
    if(orderLink) {
        const orderUrl=new URL(orderLink,base+'/');
        const contextPath = new URL(base).pathname.replace(/\/$/, '');
        await checkLayout(s,orderUrl.pathname.slice(contextPath.length)+orderUrl.search);
        assert.ok(await evaluate(s,'!!document.querySelector(".order-meta")'));
    }
    await evaluate(s, 'document.querySelector("[data-notifications] summary").click()');
    await until(s,'!document.querySelector("[data-notification-status]").textContent.includes("Đang tải")');
    for(const width of widths) {await viewport(s,width);assert.ok(await evaluate(s,'document.documentElement.scrollWidth<=innerWidth+1'));matrix.push({route:'notification-panel',width,result:'PASS'});}
    await evaluate(s, 'document.querySelector(".support-launch").click()');
    await until(s,'document.querySelector(".support-panel") && !document.querySelector(".support-panel").hidden');
    for(const width of widths) {await viewport(s,width);assert.ok(await evaluate(s,'document.documentElement.scrollWidth<=innerWidth+1'));matrix.push({route:'chat-panel',width,result:'PASS'});}
    await navigate(s,'/products?id=1');
    await evaluate(s,'document.querySelector("button[value=buy]").click()');
    await until(s,'location.pathname.endsWith("/checkout")&&document.querySelector(".payment-options")');
    await checkLayout(s,'/checkout');
    await fs.mkdir('build/refinement-results',{recursive:true});
    await fs.writeFile('build/refinement-results/responsive.json',JSON.stringify(matrix,null,2));
    console.log('CUSTOMER_REFINEMENT_PASS '+matrix.length+' viewport checks, header/category/history/empty state, checkout and panels');
} finally {
    for(const browserContextId of contexts) await send('Target.disposeBrowserContext',{browserContextId});
    socket.close();
}
