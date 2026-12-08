(() => {
    const root = document.querySelector('[data-work-summary]');
    if (!root) return;
    const active = () => window.shopActivity?.active() ?? !document.hidden;
    const feedback = document.querySelector('[data-work-feedback]');
    let timer, busy = false;
    async function refresh() {
        clearTimeout(timer);
        if (!active() || busy) return;
        busy = true;
        try {
            const url = new URL(root.dataset.workSummary, location.href);
            url.searchParams.delete('summary');
            const response = await fetch(url, {credentials: 'same-origin', cache: 'no-store'});
            if (!response.ok || response.redirected) throw new Error();
            const page = new DOMParser().parseFromString(await response.text(), 'text/html');
            if (!page.querySelector('[data-work-summary]')) throw new Error();
            const focusedLink = document.activeElement?.closest('main a')?.getAttribute('href');
            for (const selector of ['.metric-grid', '.work-queues', '.management-panel']) {
                const current = document.querySelectorAll(selector);
                const next = page.querySelectorAll(selector);
                current.forEach((element, index) => {
                    if (next[index]) element.innerHTML = next[index].innerHTML;
                });
            }
            if (focusedLink) {
                [...document.querySelectorAll('main a')].find(link => link.getAttribute('href') === focusedLink)?.focus({preventScroll:true});
            }
            feedback.textContent = '';
        } catch (_) {
            feedback.textContent = 'Chưa cập nhật được tổng quan. Đang thử lại…';
        } finally {
            busy = false;
            if (active()) timer = setTimeout(refresh, 10000);
        }
    }
    document.addEventListener('visibilitychange', refresh);
    document.addEventListener('shop-active', refresh);
    refresh();
})();
