(() => {
    const root = document.querySelector('[data-work-summary]');
    if (!root) return;
    const feedback = document.querySelector('[data-work-feedback]');
    let timer, busy = false;
    async function refresh() {
        clearTimeout(timer);
        if (document.hidden || busy) return;
        busy = true;
        try {
            const response = await fetch(root.dataset.workSummary, {credentials: 'same-origin', cache: 'no-store'});
            if (!response.ok) throw new Error();
            const counts = await response.json();
            for (const element of document.querySelectorAll('[data-work-count]')) {
                const count = counts[element.dataset.workCount];
                element.textContent = String(count);
                element.dataset.count = String(count);
            }
            document.querySelector('[data-metric=pending]').dataset.value = String(counts.pending);
            feedback.textContent = '';
        } catch (_) {
            feedback.textContent = 'Chưa cập nhật được số đơn. Đang thử lại…';
        } finally {
            busy = false;
            if (!document.hidden) timer = setTimeout(refresh, 10000);
        }
    }
    document.addEventListener('visibilitychange', refresh);
    refresh();
})();
