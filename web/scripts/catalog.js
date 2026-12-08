(() => {
    const form = document.querySelector('.catalog-filters');
    if (!form) return;
    const catalog = document.querySelector('#catalog');
    const results = document.querySelector('#catalog-results');
    const search = form.elements.search_keyword;
    let timer;
    let pending;
    const headerSearch = document.querySelector('.header-search');
    const toggle = form.querySelector('.filter-toggle');
    toggle.hidden = false;
    form.classList.add('collapsible');
    toggle.addEventListener('click', () => {
        const expanded = toggle.getAttribute('aria-expanded') !== 'true';
        toggle.setAttribute('aria-expanded', String(expanded));
        toggle.textContent = expanded ? 'Thu gọn bộ lọc' : 'Mở bộ lọc';
        form.classList.toggle('expanded', expanded);
    });
    headerSearch.addEventListener('submit', event => {
        event.preventDefault();
        search.value = headerSearch.elements.search_keyword.value;
        apply(0, null, true);
    });
    if (new URL(location.href).searchParams.get('search_keyword') && !location.hash) {
        requestAnimationFrame(() => catalog.scrollIntoView({block:'start'}));
    }

    const scrollKey = url => 'catalog-scroll:' + url.pathname + url.search;
    catalog.closest('main').addEventListener('click', event => {
        const link = event.target.closest('a');
        if (link?.matches('.category-shortcuts a, .filter-title .filter-reset')) {
            if (event.button !== 0 || event.ctrlKey || event.metaKey || event.shiftKey || event.altKey) return;
            event.preventDefault();
            apply(0, new URL(link.href));
            return;
        }
        if (link && new URL(link.href).searchParams.has('id')) {
            try { sessionStorage.setItem(scrollKey(new URL(location.href)), String(scrollY)); } catch (_) {}
            const detail = new URL(link.href);
            detail.searchParams.set('return_to', 'products?' + location.search.slice(1));
            link.href = detail;
        }
    });
    try {
        const key = scrollKey(new URL(location.href));
        const saved = sessionStorage.getItem(key);
        if (saved !== null) {
            sessionStorage.removeItem(key);
            requestAnimationFrame(() => scrollTo(0, Number(saved)));
        }
    } catch (_) {}

    function apply(delay = 0, suppliedUrl, scrollResults = false, updateHistory = true) {
        clearTimeout(timer);
        pending?.abort();
        results.removeAttribute('aria-busy');
        const low = form.elements.min_price, high = form.elements.max_price;
        high.setCustomValidity(!suppliedUrl && low.value && high.value && Number(low.value) > Number(high.value)
                ? 'Giá tối đa phải lớn hơn hoặc bằng giá tối thiểu.' : '');
        if (!suppliedUrl && !form.reportValidity()) return;
        const controller = new AbortController();
        pending = controller;
        const url = suppliedUrl || new URL(form.action);
        if (!suppliedUrl) {
            for (const [name, value] of new FormData(form)) {
                if (value.trim()) url.searchParams.set(name, value.trim());
            }
        }
        timer = setTimeout(async () => {
            results.setAttribute('aria-busy', 'true');
            try {
                const response = await fetch(url, {signal: controller.signal});
                if (!response.ok) throw new Error();
                const page = new DOMParser().parseFromString(await response.text(), 'text/html');
                if (controller.signal.aborted) return;
                const updated = page.querySelector('#catalog-results');
                if (!updated) throw new Error();
                results.replaceChildren(...updated.childNodes);
                document.querySelector('.result-count').textContent = page.querySelector('.result-count').textContent;
                const shortcuts = document.querySelector('.category-shortcuts');
                const nextShortcuts = page.querySelector('.category-shortcuts');
                if (shortcuts && nextShortcuts) shortcuts.replaceWith(nextShortcuts);
                for (const selector of ['.popular-section']) {
                    const existing = document.querySelector(selector);
                    const next = page.querySelector(selector);
                    if (existing && !next) existing.remove();
                    if (existing && next) existing.replaceWith(next);
                    if (!existing && next) catalog[selector === '.hero' ? 'before' : 'after'](next);
                }
                if (suppliedUrl) {
                    const fresh = page.querySelector('.catalog-filters');
                    for (const input of form.querySelectorAll('[name]')) {
                        if (input.type === 'checkbox') input.checked = fresh.elements[input.name].checked;
                        else input.value = fresh.elements[input.name].value;
                    }
                }
                headerSearch.elements.search_keyword.value = search.value;
                for (const input of headerSearch.querySelectorAll('input[type=hidden]')) input.remove();
                for (const [name, value] of new FormData(form)) {
                    if (name === 'search_keyword' || !value.trim()) continue;
                    const input = document.createElement('input');
                    input.type = 'hidden'; input.name = name; input.value = value;
                    headerSearch.append(input);
                }
                if (updateHistory && url.pathname + url.search !== location.pathname + location.search) {
                    history.pushState(null, '', url.pathname + url.search);
                }
                if (scrollResults) catalog.scrollIntoView({block:'start'});
            } catch (error) {
                if (!controller.signal.aborted) location.assign(url);
            } finally {
                if (!controller.signal.aborted) results.removeAttribute('aria-busy');
            }
        }, delay);
    }
    form.addEventListener('submit', event => { event.preventDefault(); apply(); });
    form.addEventListener('change', event => { if (event.target.matches('select, [type=checkbox]')) apply(); });
    form.addEventListener('input', event => { if (event.target.type === 'number') apply(400); });
    window.addEventListener('popstate', () => apply(0, new URL(location.href), false, false));
    results.addEventListener('click', event => {
        const chip = event.target.closest('.active-filters a, .catalog-pager a');
        if (!chip || event.ctrlKey || event.metaKey || event.shiftKey || event.altKey) return;
        event.preventDefault();
        apply(0, new URL(chip.href));
        if (chip.closest('.catalog-pager')) catalog.scrollIntoView({block:'start'});
        else headerSearch.elements.search_keyword.focus({preventScroll: true});
    });
})();
