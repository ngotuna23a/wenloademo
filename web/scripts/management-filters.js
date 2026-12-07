(() => {
    if (!document.querySelector('form[data-auto-filter]')) return;

    let timer;
    let pending;
    let revision = 0;

    function enhance() {
        document.querySelectorAll('form[data-auto-filter] [data-filter-submit]').forEach(button => {
            button.hidden = true;
            button.style.display = 'none';
        });
    }

    function feedback(form, message) {
        let notice = form.querySelector('[data-filter-feedback]');
        if (!notice) {
            notice = document.createElement('p');
            notice.dataset.filterFeedback = '';
            notice.setAttribute('role', 'status');
            notice.style.flexBasis = '100%';
            notice.style.gridColumn = '1 / -1';
            form.append(notice);
        }
        notice.textContent = message;
        notice.hidden = !message;
    }

    function valid(form) {
        const from = form.elements.namedItem('from');
        const to = form.elements.namedItem('to');
        if (to) {
            to.setCustomValidity(from?.value && to.value && from.value > to.value
                ? 'Ngày kết thúc phải bằng hoặc sau ngày bắt đầu.' : '');
        }
        if (!form.checkValidity()) {
            feedback(form, 'Kiểm tra lại giá trị bộ lọc để xem kết quả.');
            return false;
        }
        return true;
    }

    function apply(form, delay = 0, suppliedUrl = null, fromHistory = false) {
        clearTimeout(timer);
        pending?.abort();
        const version = ++revision;
        document.querySelector('main.page-shell')?.removeAttribute('aria-busy');
        feedback(form, '');
        if (!suppliedUrl && !valid(form)) return;

        const url = suppliedUrl || new URL(form.getAttribute('action') || location.pathname, location.href);
        if (url.origin !== location.origin) return;
        if (!suppliedUrl) {
            url.search = '';
            for (const [name, value] of new FormData(form)) {
                if (typeof value === 'string' && value.trim()) url.searchParams.set(name, value.trim());
            }
        }

        const controller = new AbortController();
        pending = controller;
        timer = setTimeout(async () => {
            const main = document.querySelector('main.page-shell');
            main.setAttribute('aria-busy', 'true');
            feedback(form, 'Đang cập nhật kết quả…');
            try {
                const response = await fetch(url, {
                    signal: controller.signal,
                    credentials: 'same-origin',
                    headers: { Accept: 'text/html' }
                });
                if (response.redirected) {
                    if (version === revision) location.assign(response.url);
                    return;
                }
                if (!response.ok) throw new Error('Filter request failed');
                const page = new DOMParser().parseFromString(await response.text(), 'text/html');
                if (version !== revision || controller.signal.aborted) return;
                const next = page.querySelector('main.page-shell');
                const nextForm = next?.querySelector('form[data-auto-filter]');
                if (!next || !nextForm) throw new Error('Filter response unavailable');

                const focused = form.contains(document.activeElement) ? document.activeElement : null;
                const focusName = focused?.name;
                const start = focused?.selectionStart;
                const end = focused?.selectionEnd;
                if (!suppliedUrl) {
                    for (const input of form.querySelectorAll('[name]')) {
                        const replacement = nextForm.elements.namedItem(input.name);
                        if (replacement) replacement.value = input.value;
                    }
                }
                main.replaceWith(next);
                enhance();
                document.title = page.title;
                if (!fromHistory && url.href !== location.href) {
                    history.pushState(null, '', url.pathname + url.search + url.hash);
                }
                if (focusName) {
                    const replacement = nextForm.elements.namedItem(focusName);
                    replacement?.focus({ preventScroll: true });
                    if (start !== null && start !== undefined && replacement?.setSelectionRange) {
                        try { replacement.setSelectionRange(start, end); } catch (_) {}
                    }
                }
            } catch (error) {
                if (!controller.signal.aborted && version === revision) {
                    feedback(form, 'Chưa tải được kết quả. Hãy đổi bộ lọc hoặc nhấn Enter để thử lại.');
                }
            } finally {
                if (version === revision) document.querySelector('main.page-shell')?.removeAttribute('aria-busy');
            }
        }, delay);
    }

    document.addEventListener('submit', event => {
        const form = event.target.closest('form[data-auto-filter]');
        if (!form) return;
        event.preventDefault();
        apply(form);
    });
    document.addEventListener('input', event => {
        const form = event.target.closest('form[data-auto-filter]');
        if (!form) return;
        if (event.isComposing) {
            clearTimeout(timer);
            pending?.abort();
            revision++;
            document.querySelector('main.page-shell')?.removeAttribute('aria-busy');
            return;
        }
        apply(form, event.target.type === 'date' ? 0 : 300);
    });
    document.addEventListener('compositionend', event => {
        const form = event.target.closest('form[data-auto-filter]');
        if (form) apply(form, 300);
    });
    document.addEventListener('change', event => {
        const form = event.target.closest('form[data-auto-filter]');
        if (form && event.target.matches('select, input[type=date], input[type=checkbox]')) apply(form);
    });
    document.addEventListener('click', event => {
        const link = event.target.closest('form[data-auto-filter] a');
        if (!link || event.button !== 0 || event.ctrlKey || event.metaKey || event.shiftKey || event.altKey) return;
        const form = link.closest('form');
        const url = new URL(link.href);
        const action = new URL(form.getAttribute('action') || location.pathname, location.href);
        if (url.origin !== location.origin || url.pathname !== action.pathname) return;
        event.preventDefault();
        apply(form, 0, url);
    });
    window.addEventListener('popstate', () => {
        const form = document.querySelector('form[data-auto-filter]');
        if (form) apply(form, 0, new URL(location.href), true);
    });
    enhance();
})();
