(() => {
    const link = document.querySelector('[data-admin-support]');
    if (!link) return;
    const active = () => window.shopActivity?.active() ?? !document.hidden;
    const inbox = document.querySelector('[data-support-inbox]');
    const contacts = inbox?.querySelector('[data-support-contacts]');
    let busy = false;
    let refreshAgain = false;
    let timer;
    let previous = '';
    const filters = document.querySelector('[data-inbox-filters]');
    let filterTimer;
    const filterKey = () => location.search;
    async function refresh() {
        if (!active()) return;
        if (busy) { refreshAgain = true; return; }
        busy = true;
        try {
            const url = new URL(link.dataset.endpoint, location.href);
            const key = filterKey();
            if (inbox) for(const [name,value] of new URLSearchParams(key)) url.searchParams.set(name,value);
            url.searchParams.set(inbox ? 'inbox' : 'summary', '1');
            if (inbox) url.searchParams.set('page', new URLSearchParams(key).get('page') || '1');
            const response = await fetch(url, {credentials: 'same-origin', cache: 'no-store'});
            if (!response.ok) throw new Error();
            const data = await response.json();
            if (key !== filterKey()) return;
            document.querySelectorAll('[data-admin-unread]').forEach(badge => {
                badge.hidden = data.unread === 0;
                badge.textContent = data.unread > 99 ? '99+' : String(data.unread);
            });
            if (!inbox) return;
            inbox.querySelector('[data-inbox-status]').textContent = 'Tự động cập nhật tin nhắn';
            const page = Number(new URLSearchParams(key).get('page') || '1');
            const nav = inbox.querySelector('.support-pages');
            nav.replaceChildren();
            for(const [text,number,visible] of [['Trước',page-1,page>1],['Trang '+page,0,true],['Tiếp',page+1,data.more]]) {
                if(!visible) continue;
                const item=document.createElement(number ? 'a' : 'span'); item.textContent=text;
                if(number) { const target=new URL(location.href);target.searchParams.set('page',number);item.href=target;item.className='button'; }
                nav.append(item);
            }
            const serialized = JSON.stringify(data.items);
            if (serialized === previous) return;
            previous = serialized;
            const selected = document.querySelector('[data-support][data-role="ADMIN"]')?.dataset.conversation;
            const focused = document.activeElement?.closest('[data-support-contact]')?.dataset.supportContact;
            const scrollTop = inbox.scrollTop;
            const fragment = document.createDocumentFragment();
            for (const item of data.items) {
                const button = document.createElement('button');
                button.type = 'button'; button.className = 'support-contact'; button.dataset.supportContact = item.id;
                button.setAttribute('aria-pressed', String(String(item.id) === selected));
                const heading = document.createElement('span');
                const name = document.createElement('strong'); name.textContent = item.name; heading.append(name);
                if (item.unread > 0) {
                    const count = document.createElement('b'); count.className = 'support-count';
                    count.textContent = `${item.unread} chưa đọc`; heading.append(count);
                }
                const preview = document.createElement('p'); preview.textContent = item.preview;
                const time = document.createElement('small'); time.textContent = item.time;
                button.append(heading, preview, time); fragment.append(button);
            }
            if (!data.items.length) {
                const empty = document.createElement('p'); empty.className = 'support-empty';
                const params = new URLSearchParams(location.search);
                empty.textContent = params.get('q') ? 'Không tìm thấy hội thoại phù hợp.'
                    : params.get('unread') === '1' ? 'Bạn đã đọc hết tin nhắn.' : 'Chưa có tin nhắn khách hàng.'; fragment.append(empty);
            }
            contacts.replaceChildren(fragment);
            if (focused) contacts.querySelector(`[data-support-contact="${focused}"]`)?.focus({preventScroll: true});
            inbox.scrollTop = scrollTop;
        } catch (_) {
            if (inbox) inbox.querySelector('[data-inbox-status]').textContent = 'Chưa kết nối được. Đang thử lại…';
        } finally {
            busy = false;
            if (refreshAgain) { refreshAgain = false; refresh(); }
        }
    }
    function schedule() {
        clearTimeout(timer);
        if (active()) timer = setTimeout(async () => { await refresh(); schedule(); }, 5000);
    }
    document.addEventListener('visibilitychange', () => { refresh(); schedule(); });
    document.addEventListener('shop-active', () => { refresh(); schedule(); });
    document.addEventListener('support-read', refresh);
    function apply(url) {
        history.pushState(null,'',url);
        previous='';
        refresh(); schedule();
    }
    function applyFilters() {
        const url=new URL(location.href); url.search='';
        for(const [name,value] of new FormData(filters)) if(value) url.searchParams.set(name,value);
        apply(url);
    }
    filters?.addEventListener('submit',event=>{event.preventDefault();clearTimeout(filterTimer);applyFilters();});
    filters?.addEventListener('input',()=>{clearTimeout(filterTimer);filterTimer=setTimeout(applyFilters,300);});
    filters?.addEventListener('change',()=>{clearTimeout(filterTimer);applyFilters();});
    document.querySelector('[data-inbox-reset]')?.addEventListener('click',event=>{event.preventDefault();filters.reset();filters.elements.q.value='';filters.elements.unread.checked=false;applyFilters();});
    inbox?.querySelector('.support-pages').addEventListener('click',event=>{const anchor=event.target.closest('a');if(anchor){event.preventDefault();apply(anchor.href);}});
    window.addEventListener('popstate',()=>{
        if(!filters)return;
        const params=new URLSearchParams(location.search); filters.elements.q.value=params.get('q')||'';filters.elements.unread.checked=params.get('unread')==='1';previous='';refresh();
    });
    refresh(); schedule();
})();
