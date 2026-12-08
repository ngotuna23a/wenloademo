(() => {
    const root = document.querySelector('[data-notifications]');
    if (!root) return;
    const count = root.querySelector('[data-notification-count]');
    const list = root.querySelector('[data-notification-list]');
    const status = root.querySelector('[data-notification-status]');
    const readAll = root.querySelector('[data-notification-read-all]');
    const summary = root.querySelector('summary');
    const dates = new Intl.DateTimeFormat('vi-VN', {day: '2-digit', month: '2-digit', hour: '2-digit', minute: '2-digit', timeZone: 'Asia/Ho_Chi_Minh'});
    let newest = 0, unread = 0, revision = 0;
    let controller, timer, loading = false, stopped = false, writing = 0;

    async function api(options = {}) {
        const response = await fetch(root.dataset.endpoint, {credentials: 'same-origin', cache: 'no-store', ...options});
        if (response.status === 401 || response.status === 403) { stopped = true; clearTimeout(timer); }
        const data = await response.json();
        if (!response.ok) throw new Error(data.error || 'Chưa tải được thông báo.');
        return data;
    }
    function render(data) {
        unread = data.unread;
        count.hidden = unread === 0;
        count.textContent = unread > 99 ? '99+' : String(unread);
        summary.setAttribute('aria-label', unread ? `Thông báo đơn hàng, ${unread} chưa đọc` : 'Thông báo đơn hàng');
        status.textContent = unread ? `${unread} thông báo chưa đọc` : 'Bạn đã đọc hết thông báo.';
        newest = data.items[0]?.id || 0;
        readAll.disabled = !unread || writing > 0;
        const fragment = document.createDocumentFragment();
        for (const item of data.items) {
            const row = document.createElement('li');
            row.dataset.unread = String(item.unread);
            const link = document.createElement('a');
            link.href = `${root.dataset.orders}?id=${item.orderId}`;
            link.dataset.notificationId = String(item.id);
            const title = document.createElement('strong'); title.textContent = item.title;
            const body = document.createElement('span'); body.textContent = item.body;
            const time = document.createElement('time'); time.dateTime = item.time; time.textContent = dates.format(new Date(item.time));
            link.append(title, body, time); row.append(link); fragment.append(row);
        }
        if (!data.items.length) {
            const empty = document.createElement('li'); empty.className = 'notification-empty';
            empty.textContent = 'Thông báo xác nhận, giao hàng và phản hồi đơn sẽ xuất hiện tại đây.';
            fragment.append(empty);
        }
        list.replaceChildren(fragment);
    }
    async function load(force = false) {
        if (stopped || document.hidden || loading && !force) return;
        controller?.abort(); controller = new AbortController();
        const version = ++revision;
        loading = true;
        try {
            const data = await api({signal: controller.signal});
            if (version === revision) render(data);
        } catch (error) {
            if (version === revision && error.name !== 'AbortError') status.textContent = error.message;
        } finally { if (version === revision) loading = false; }
    }
    async function mark(id, all = false) {
        writing++; readAll.disabled = true;
        ++revision; controller?.abort(); loading = false;
        try {
            await api({method: 'POST', body: new URLSearchParams({csrfToken: root.dataset.csrf, action: all ? 'readAll' : 'read', id: String(id)})});
            await load(true);
        } finally { writing--; readAll.disabled = !unread || writing > 0; }
    }
    list.addEventListener('click', async event => {
        const link = event.target.closest('a[data-notification-id]');
        if (!link || event.button !== 0 || event.ctrlKey || event.metaKey || event.shiftKey || event.altKey) return;
        event.preventDefault();
        try { await mark(Number(link.dataset.notificationId)); }
        catch (error) { status.textContent = error.message; }
        location.assign(link.href);
    });
    readAll.addEventListener('click', async () => {
        if (!newest || !unread || writing) return;
        try { await mark(newest, true); }
        catch (error) { status.textContent = error.message; }
    });
    root.addEventListener('toggle', () => { if (root.open) load(true); });
    document.addEventListener('click', event => { if (root.open && !root.contains(event.target)) root.open = false; });
    document.addEventListener('keydown', event => { if (event.key === 'Escape' && root.open) { root.open = false; summary.focus(); } });
    function schedule() {
        clearTimeout(timer);
        if (!document.hidden && !stopped) timer = setTimeout(async () => { await load(); schedule(); }, 10000);
    }
    document.addEventListener('visibilitychange', () => { if (!document.hidden) load(true); schedule(); });
    load(); schedule();
})();
