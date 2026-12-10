(() => {
    const root = document.querySelector('[data-support]');
    if (!root) return;
    const admin = root.dataset.role === 'ADMIN';
    const panel = admin ? root : root.querySelector('.support-panel');
    const launch = root.querySelector('.support-launch');
    const unreadBadge = root.querySelector('[data-support-unread]');
    const log = root.querySelector('[data-support-messages]');
    const status = root.querySelector('[data-support-status]');
    const form = root.querySelector('.support-compose');
    const older = root.querySelector('[data-support-older]');
    const modeButton = root.querySelector('[data-support-mode]');
    const active = () => window.shopActivity?.active() ?? !document.hidden;
    let conversation = 0;
    const drafts = new Map();
    let messages = [];
    const products = new Map();
    let open = admin;
    let loading = false;
    let sending = false;
    let generation = 0;
    let requestKey = null;
    let readThrough = 0;
    let marking = false;
    let unreadController;
    let unreadRevision = 0;
    let timer;
    let positionFrame = 0;
    function positionLauncher() {
        positionFrame = 0;
        if (admin) return;
        root.style.bottom = '';
        root.style.visibility = '';
        root.style.setProperty('--support-height', `${window.visualViewport?.height || window.innerHeight}px`);
        if (open) {
            const viewport = window.visualViewport;
            if (viewport) root.style.bottom = `${Math.max(12, window.innerHeight - viewport.height - viewport.offsetTop + 12)}px`;
            return;
        }
        const launcher = launch.getBoundingClientRect();
        const viewport = window.visualViewport;
        const viewportTop = viewport?.offsetTop || 0;
        const viewportBottom = viewportTop + (viewport?.height || window.innerHeight);
        let top = viewportBottom - 12 - launcher.height;
        const actions = [...document.querySelectorAll('main button, main input, main textarea, main select, main .button, .order-open, .payment-choice, .catalog-filters .filter-title')]
            .map(button => button.getBoundingClientRect())
            .filter(rect => rect.bottom > 0 && rect.top < window.innerHeight
                && rect.left < launcher.right && rect.right > launcher.left)
            .sort((a, b) => b.top - a.top);
        for (const action of actions) {
            if (action.top < top + launcher.height + 8 && action.bottom > top - 8) {
                top = action.top - launcher.height - 8;
            }
        }
        if (top < viewportTop + 12) {
            root.style.visibility = 'hidden';
        } else {
            root.style.bottom = `${Math.max(12, window.innerHeight - top - launcher.height)}px`;
        }
    }
    function queueLauncherPosition() {
        if (!positionFrame) positionFrame = requestAnimationFrame(positionLauncher);
    }
    if (!admin) {
        window.addEventListener('scroll', queueLauncherPosition, {passive: true});
        window.addEventListener('resize', queueLauncherPosition);
        window.visualViewport?.addEventListener('resize', queueLauncherPosition);
        window.visualViewport?.addEventListener('scroll', queueLauncherPosition);
        document.addEventListener('focusin', queueLauncherPosition);
        document.addEventListener('focusout', queueLauncherPosition);
        new MutationObserver(queueLauncherPosition).observe(document.body, {childList: true, subtree: true});
        queueLauncherPosition();
    }
    const endpoint = (before = 0) => {
        const url = new URL(root.dataset.endpoint, location.href);
        if (admin) url.searchParams.set('conversation', conversation);
        if (before) url.searchParams.set('before', before);
        return url;
    };
    async function api(url, options = {}) {
        const response = await fetch(url, {credentials: 'same-origin', ...options});
        const type = response.headers.get('content-type') || '';
        if (!type.includes('application/json')) throw new Error('Phiên đã thay đổi. Vui lòng tải lại trang.');
        const data = await response.json();
        if (!response.ok) throw new Error(data.error || 'Chưa kết nối được. Vui lòng thử lại.');
        return data;
    }
    function render(scroll) {
        const fragment = document.createDocumentFragment();
        for (const message of messages) {
            const article = document.createElement('article');
            article.className = 'support-message';
            article.dataset.own = String(message.role === root.dataset.role);
            const text = document.createElement('p');
            if (message.role === 'BOT') {
                let start = 0;
                for (const match of message.body.matchAll(/\[(?:SP:([1-9][0-9]{0,9})|SHOP:(products|cart|orders))\]/g)) {
                    text.append(document.createTextNode(message.body.slice(start, match.index)));
                    const link = document.createElement('a');
                    const url = new URL(root.dataset.endpoint, location.href);
                    const destination = match[2] === 'orders' ? '/orders' : '/products';
                    url.pathname = url.pathname.replace(/\/(support|admin\/chat)$/, destination);
                    url.search = '';
                    if (match[1]) url.searchParams.set('id', match[1]);
                    else if (match[2] === 'cart') url.searchParams.set('action', 'cart');
                    link.href = url.href;
                    link.textContent = match[1] ? 'Xem chi tiết sản phẩm' : match[2] === 'orders' ? 'Mở Đơn của tôi' : match[2] === 'cart' ? 'Mở Giỏ hàng' : 'Xem sản phẩm';
                    const product = match[1] && products.get(Number(match[1]));
                    if (product) {
                        link.className = 'support-product';
                        const image = document.createElement('img');
                        const imageUrl = new URL(product.image, location.href);
                        if (imageUrl.origin === location.origin) image.src = imageUrl.href;
                        image.alt = ''; image.width = 64; image.height = 64; image.loading = 'lazy';
                        image.addEventListener('error', () => { image.hidden = true; }, {once: true});
                        const info = document.createElement('span');
                        const name = document.createElement('strong'); name.textContent = product.name;
                        const price = document.createElement('b'); price.textContent = new Intl.NumberFormat('vi-VN').format(product.price) + ' đ';
                        const stock = document.createElement('small'); stock.textContent = product.stock + ' · Giá hiện tại';
                        const action = document.createElement('span'); action.textContent = 'Xem chi tiết';
                        info.append(name, price, stock, action); link.replaceChildren(image, info);
                    }
                    text.append(link); start = match.index + match[0].length;
                }
                text.append(document.createTextNode(message.body.slice(start)));
            } else text.textContent = message.body;
            const time = document.createElement('small');
            time.textContent = `${message.role === 'BOT' ? 'Trợ lý AI · TUNA SHOP' : message.role === 'ADMIN' ? 'TUNA SHOP' : 'Khách hàng'} · ${message.time.slice(0, 16)}`;
            article.append(text, time);
            fragment.append(article);
        }
        if (!messages.length) {
            const empty = document.createElement('p');
            empty.className = 'support-empty';
            empty.textContent = 'Bắt đầu trò chuyện với cửa hàng.';
            fragment.append(empty);
        }
        log.replaceChildren(fragment);
        if (scroll) log.scrollTop = log.scrollHeight;
    }
    async function post(values, url = endpoint()) {
        return api(url, {method: 'POST', body: new URLSearchParams({csrfToken: root.dataset.csrf, ...values})});
    }
    function showUnread(count) {
        if (admin || !unreadBadge) return;
        unreadBadge.hidden = count === 0;
        unreadBadge.textContent = count > 99 ? '99+' : String(count);
        launch.setAttribute('aria-label', count ? `Chat CSKH, ${count} tin nhắn chưa đọc` : 'Chat CSKH');
        queueLauncherPosition();
    }
    async function checkUnread() {
        if (admin || !active()) return;
        unreadController?.abort();
        unreadController = new AbortController();
        const version = ++unreadRevision;
        const url = endpoint(); url.searchParams.set('summary', '1');
        try {
            const data = await api(url, {signal: unreadController.signal, cache: 'no-store'});
            if (version === unreadRevision) showUnread(data.unread);
        } catch (_) { /* Keep the last known count while offline. */ }
    }
    async function markRead() {
        const last = messages.at(-1)?.id || 0;
        if (!open || document.hidden || marking || last <= readThrough
                || log.scrollHeight - log.scrollTop - log.clientHeight >= 80) return;
        marking = true;
        const version = generation;
        try {
            await post({action: 'read', through: last});
            if (version !== generation) return;
            readThrough = last;
            if (admin) {
                document.querySelector(`[data-support-contact="${conversation}"] .support-count`)?.remove();
                document.dispatchEvent(new Event('support-read'));
            }
            else await checkUnread();
        } catch (error) { if (version === generation) status.textContent = error.message; }
        finally { marking = false; }
    }
    async function load(before = 0) {
        if (!open || !active() || loading || (admin && !conversation)) return;
        loading = true;
        const version = generation;
        const url = endpoint(before);
        try {
            const data = await api(url);
            if (version !== generation) return;
            if (!admin) showUnread(data.unread);
            if (modeButton && typeof data.botEnabled === 'boolean') {
                const suggestions = root.querySelector('[data-support-suggestions]');
                if (suggestions) suggestions.hidden = !data.botEnabled;
                modeButton.dataset.mode = data.botEnabled ? 'human' : 'auto';
                modeButton.textContent = data.botEnabled ? 'Gặp nhân viên' : 'Bật trợ lý AI';
                root.querySelector('[data-support-mode-label]').textContent = data.botEnabled
                    ? 'Trợ lý AI · Sản phẩm & chính sách' : 'Đang trò chuyện với nhân viên';
            }
            const atBottom = log.scrollHeight - log.scrollTop - log.clientHeight < 80;
            const previousHeight = log.scrollHeight;
            // A long background interval can produce more than one history page.
            // Restart from the latest page so older messages remain reachable.
            if (!before && data.more && messages.length && data.messages[0]?.id > messages.at(-1).id) {
                messages = [];
            }
            const known = new Set(messages.map(message => message.id));
            const previousProducts = JSON.stringify([...products]);
            for (const message of data.messages) if (message.role === 'BOT') {
                for (const match of message.body.matchAll(/\[SP:([1-9][0-9]{0,9})\]/g)) products.delete(Number(match[1]));
            }
            for (const product of data.products || []) products.set(product.id, product);
            const additions = data.messages.filter(message => !known.has(message.id));
            if (additions.length || !messages.length || previousProducts !== JSON.stringify([...products])) {
                messages = [...messages, ...additions].sort((a, b) => a.id - b.id);
                render(!before && atBottom);
                if (before) log.scrollTop += log.scrollHeight - previousHeight;
            }
            if (before || messages.length <= 50) older.hidden = !data.more;
            if (!before) await markRead();
            if (!sending) status.textContent = '';
        } catch (error) { if (version === generation) status.textContent = error.message; }
        finally { loading = false; }
    }
    function schedule() {
        clearTimeout(timer);
        if (active()) timer = setTimeout(async () => { if (open) await load(); else await checkUnread(); schedule(); }, 5000);
    }
    function show() {
        open = true;
        panel.hidden = false;
        queueLauncherPosition();
        launch?.setAttribute('aria-expanded', 'true');
        load(); schedule();
        form.elements.body.focus();
    }
    launch?.addEventListener('click', () => {
        if (open) close(); else show();
    });
    function close() {
        open = false; panel.hidden = true;
        schedule();
        queueLauncherPosition();
        launch?.setAttribute('aria-expanded', 'false'); launch?.focus();
    }
    root.querySelector('[data-support-close]')?.addEventListener('click', close);
    document.addEventListener('keydown', event => { if (event.key === 'Escape' && open && !admin) close(); });
    document.querySelectorAll('[data-open-support]').forEach(button => button.addEventListener('click', show));
    older.addEventListener('click', () => load(messages[0]?.id || 0));
    document.addEventListener('visibilitychange', () => { if (!document.hidden) { if (open) load(); else checkUnread(); } schedule(); });
    document.addEventListener('shop-active', () => { if (open) load(); else checkUnread(); schedule(); });
    log.addEventListener('scroll', markRead, {passive: true});
    document.querySelector('[data-support-contacts]')?.addEventListener('click', event => {
        const button = event.target.closest('[data-support-contact]');
        if (!button) return;
        if (sending) return;
        if (conversation === Number(button.dataset.supportContact)) return;
        if (conversation) drafts.set(conversation, form.elements.body.value);
        generation++;
        conversation = Number(button.dataset.supportContact);
        root.dataset.conversation = String(conversation);
        messages = []; readThrough = 0; requestKey = null;
        products.clear();
        form.hidden = false;
        form.reset();
        form.elements.body.value = drafts.get(conversation) || '';
        root.querySelector('[data-support-title]').textContent = button.querySelector('strong').textContent;
        document.querySelectorAll('[data-support-contact]').forEach(item => item.setAttribute('aria-pressed', String(item === button)));
        render(true); load(); schedule();
    });
    form.addEventListener('submit', async event => {
        event.preventDefault();
        const body = form.elements.body.value.trim();
        if (!body || sending) return;
        sending = true;
        status.textContent = !admin && modeButton?.dataset.mode === 'human' ? 'Trợ lý đang tìm thông tin…' : 'Đang gửi…';
        form.setAttribute('aria-busy', 'true');
        form.querySelector('button').disabled = true;
        form.elements.body.disabled = true;
        requestKey ||= crypto.randomUUID();
        try {
            await post({action: 'send', body, requestKey});
            form.reset(); requestKey = null;
            await load();
            status.textContent = '';
            log.scrollTop = log.scrollHeight;
        } catch (error) { status.textContent = error.message; }
        finally { sending = false; form.removeAttribute('aria-busy'); form.querySelector('button').disabled = false; form.elements.body.disabled = false; }
    });
    modeButton?.addEventListener('click', async () => {
        if (modeButton.disabled) return;
        modeButton.disabled = true;
        try { await post({action: 'mode', mode: modeButton.dataset.mode}); await load(); }
        catch (error) { status.textContent = error.message; }
        finally { modeButton.disabled = false; }
    });
    form.elements.body.addEventListener('input', () => { requestKey = null; });
    root.querySelector('[data-support-suggestions]')?.addEventListener('click', event => {
        const button = event.target.closest('[data-support-suggest]');
        if (!button || sending) return;
        form.elements.body.value = button.dataset.supportSuggest;
        requestKey = null; form.elements.body.focus();
    });
    if (admin) {
        const requested = Number(new URLSearchParams(location.search).get('conversation'));
        if (Number.isSafeInteger(requested) && requested > 0) {
            const contact = document.querySelector(`[data-support-contact="${requested}"]`);
            if (contact) contact.click();
            else {
                conversation = requested; root.dataset.conversation = String(requested);
                form.hidden = false;
                root.querySelector('[data-support-title]').textContent = `Hội thoại #${requested}`;
                render(true); load();
            }
        }
    } else checkUnread();
    schedule();
})();
