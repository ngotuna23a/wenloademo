import assert from 'node:assert/strict';

/** Continue the browser smoke's populated cart on an explicitly disposable shop. */
export async function testOrderJourney({base, evaluate, until, navigate, viewport, screenshot, send}) {
    if (base !== 'http://127.0.0.1:18081/Webbanloa')
        throw new Error('The browser order journey writes a COD order. Use the disposable shop on port 18081.');
    const click = selector => evaluate('document.querySelector(' + JSON.stringify(selector) + ').click()');
    const page = suffix => until('location.pathname.endsWith(' + JSON.stringify(suffix) + ') && document.readyState === "complete"');
    const fits = () => evaluate('document.documentElement.scrollWidth <= innerWidth + 1');
    async function logout() {
        await click('.account-dropdown summary');
        await click('form[action$="/logout"] button');
        await page('/products');
    }
    async function enterCredentials(profile) {
        const credentials = profile === 'admin' ? ['managerdemo', 'manager123'] : ['customerdemo', 'customer123'];
        await evaluate('document.querySelector("[name=username]").value=' + JSON.stringify(credentials[0])
            + ';document.querySelector("[name=password]").value=' + JSON.stringify(credentials[1]));
        await click('.login-form button[type=submit]');
    }
    async function login(profile, target) {
        await navigate('/login');
        await enterCredentials(profile);
        await page(target);
    }
    await viewport(390);
    await click('.checkout-button');
    await page('/login');
    assert.ok(await fits(), 'login overflows mobile viewport');
    await screenshot('login-mobile');
    await enterCredentials('customer');
    await page('/checkout');
    assert.ok(await fits(), 'checkout overflows mobile viewport');
    await evaluate("document.querySelector('#recipient').value='Khách kiểm thử'; document.querySelector('#phone').value='0900000000'; document.querySelector('#address').value='Địa chỉ kiểm thử giao diện'");
    await click('.delivery-layout button[type=submit]');
    await page('/orders');
    const detail = await evaluate('location.search');
    assert.match(detail, /^\?id=\d+$/);
    assert.ok((await evaluate('document.querySelector(".order-status").innerText')).includes('Chờ xác nhận'));
    await logout();
    await login('admin', '/admin');
    assert.ok(await fits(), 'inventory overflows mobile viewport');
    await viewport(1280);
    await screenshot('management-desktop');
    await click('a[href$="/admin/orders"]');
    await page('/admin/orders');
    await evaluate('document.querySelector("#order-code").value=' + JSON.stringify('TS-' + detail.slice(4)));
    await click('.order-search button');
    await until('document.querySelector(".order-state-form") !== null');
    await evaluate('document.querySelector("#next-status").value="CONFIRMED"');
    await click('.order-state-form button');
    await until('document.querySelector(".order-status").innerText === "Đã xác nhận"');
    await logout();
    await login('customer', '/products');
    await click('.account-dropdown summary');
    await click('.account-options a[href$="/orders"]');
    await page('/orders');
    await click('a[href$="' + detail + '"]');
    await until('document.querySelector(".order-meta .order-status")?.innerText === "Đã xác nhận"');
    assert.ok((await evaluate('document.querySelector("main h1").innerText')).includes('TS-' + detail.slice(4)));
    // Cancel this fixture so repeat runs return the reserved stock.
    await logout();
    await login('admin', '/admin');
    await navigate('/admin/orders' + detail);
    await evaluate('document.querySelector("#next-status").value="CANCELLED"');
    await click('.order-state-form button');
    await until('document.querySelector(".order-meta .order-status")?.innerText === "Đã hủy"');
    await navigate('/admin/dashboard');
    await viewport(1280);
    await screenshot('dashboard-desktop');
    for (const width of [360, 390, 768, 1280]) {
        await viewport(width);
        assert.ok(await fits(), 'dashboard overflows ' + width);
    }
    await navigate('/admin/products?action=new');
    for (const width of [360, 390, 768, 1280]) {
        await viewport(width);
        assert.ok(await fits(), 'product editor overflows ' + width);
    }
    const {root} = await send('DOM.getDocument');
    const {nodeId} = await send('DOM.querySelector', {nodeId: root.nodeId, selector: '#upload-image'});
    await send('DOM.setFileInputFiles', {nodeId, files: ['D:\\Webbanloa\\web\\images\\anh1.jpg']});
    await until('document.querySelector("textarea[name=gallery]").value.startsWith("media?name=")');
    await until('document.querySelector(".image-order img").complete && document.querySelector(".image-order img").naturalWidth > 0');
    assert.equal(await evaluate('document.querySelector(".edit-form button[type=submit]").disabled'), false);
    await viewport(390);
    await screenshot('product-editor-mobile');
    await navigate('/admin/stock');
    assert.ok(await fits(), 'stock ledger overflows mobile');
    await logout();
    await login('customer', '/products');
    await click('.account-dropdown summary');
    await click('.account-options a[href$="/profile"]');
    await page('/profile');
    assert.ok(await fits(), 'customer profile overflows mobile');
    await screenshot('profile-mobile');
    console.log('PASS mobile COD, manager lookup and confirmation, customer status and inventory release');
    console.log('PASS responsive dashboard, editor, real image upload preview, ledger and customer profile navigation');
}
