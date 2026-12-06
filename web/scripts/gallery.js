(() => {
    const gallery = document.querySelector('[data-gallery]');
    if (!gallery) return;

    const zoom = gallery.querySelector('.gallery-zoom');
    const preview = zoom.querySelector('img');
    const thumbs = Array.from(gallery.querySelectorAll('[data-gallery-thumb]'));
    const modal = gallery.querySelector('dialog');
    const full = modal.querySelector('img');
    const count = modal.querySelector('[data-gallery-count]');
    const photos = thumbs.length ? thumbs.map(thumb => thumb.href) : [zoom.href];
    const name = preview.alt;
    let current = 0;

    function select(index) {
        current = (index + photos.length) % photos.length;
        const label = name + ', ảnh ' + (current + 1) + ' / ' + photos.length;
        zoom.href = photos[current];
        preview.src = photos[current];
        preview.alt = label;
        if (modal.open) {
            full.src = photos[current];
            full.alt = label;
        }
        count.textContent = (current + 1) + ' / ' + photos.length;
        thumbs.forEach((thumb, i) => {
            if (i === current) thumb.setAttribute('aria-current', 'true');
            else thumb.removeAttribute('aria-current');
        });
    }

    thumbs.forEach((thumb, index) => thumb.addEventListener('click', event => {
        if (event.ctrlKey || event.metaKey || event.shiftKey || event.altKey) return;
        event.preventDefault();
        select(index);
    }));

    zoom.addEventListener('click', event => {
        if (!modal.showModal || event.ctrlKey || event.metaKey || event.shiftKey || event.altKey) return;
        event.preventDefault();
        modal.showModal();
        select(current);
    });
    modal.querySelector('[data-previous]')?.addEventListener('click', () => select(current - 1));
    modal.querySelector('[data-next]')?.addEventListener('click', () => select(current + 1));
    gallery.addEventListener('keydown', event => {
        if (event.key !== 'ArrowLeft' && event.key !== 'ArrowRight') return;
        event.preventDefault();
        select(current + (event.key === 'ArrowRight' ? 1 : -1));
        if (thumbs.includes(document.activeElement)) thumbs[current].focus();
    });

    for (const surface of [zoom, full]) {
        let start;
        let suppressClick = false;
        surface.addEventListener('pointerdown', event => {
            suppressClick = false;
            start = event.isPrimary && event.pointerType !== 'mouse' ? [event.clientX, event.clientY] : null;
        });
        surface.addEventListener('pointercancel', () => { start = null; });
        surface.addEventListener('pointerup', event => {
            if (!start || !event.isPrimary) return;
            const delta = event.clientX - start[0];
            const vertical = event.clientY - start[1];
            start = null;
            if (Math.abs(delta) < 40 || Math.abs(delta) <= Math.abs(vertical)) return;
            suppressClick = true;
            select(current + (delta < 0 ? 1 : -1));
        });
        surface.addEventListener('click', event => {
            if (suppressClick) {
                event.preventDefault();
                event.stopImmediatePropagation();
                suppressClick = false;
            }
        }, true);
    }
})();
