(() => {
    const hero = document.querySelector('[data-hero]');
    if (!hero || hero.dataset.heroInitialized) return;
    hero.dataset.heroInitialized = 'true';

    const slides = Array.from(hero.querySelectorAll('[data-hero-slide]'));
    const choices = Array.from(hero.querySelectorAll('[data-hero-index]'));
    const toggle = hero.querySelector('[data-hero-toggle]');
    const reducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)');
    let current = Math.max(0, slides.findIndex(slide => !slide.hidden));
    let paused = reducedMotion.matches;
    let hovered = false;
    let focused = hero.contains(document.activeElement);
    let timer;

    function select(index) {
        current = index;
        slides.forEach((slide, position) => {
            const active = position === current;
            slide.hidden = !active;
            slide.tabIndex = active ? 0 : -1;
            slide.setAttribute('aria-hidden', String(!active));
        });
        choices.forEach(choice => {
            const active = Number(choice.dataset.heroIndex) === current;
            choice.setAttribute('aria-pressed', String(active));
        });
    }

    function schedule() {
        clearTimeout(timer);
        if (paused || hovered || focused || document.hidden || slides.length < 2) return;
        timer = setTimeout(() => {
            select((current + 1) % slides.length);
            schedule();
        }, 5000);
    }

    function updateToggle() {
        if (!toggle) return;
        toggle.textContent = paused ? 'Tiếp tục' : 'Tạm dừng';
        toggle.setAttribute('aria-label', paused ? 'Tiếp tục trình chiếu sản phẩm' : 'Tạm dừng trình chiếu sản phẩm');
        toggle.setAttribute('aria-pressed', String(paused));
    }

    if (!slides.length) return;
    select(current);
    if (slides.length < 2) {
        choices.forEach(choice => { choice.hidden = true; });
        if (toggle) toggle.hidden = true;
        return;
    }

    choices.forEach(choice => {
        choice.addEventListener('click', () => {
            const index = Number(choice.dataset.heroIndex);
            if (!Number.isInteger(index) || index < 0 || index >= slides.length) return;
            select(index);
            schedule();
        });
    });
    toggle?.addEventListener('click', () => {
        paused = !paused;
        updateToggle();
        schedule();
    });
    hero.addEventListener('pointerenter', event => {
        if (event.pointerType === 'touch') return;
        hovered = true;
        schedule();
    });
    hero.addEventListener('pointerleave', event => {
        if (event.pointerType === 'touch') return;
        hovered = false;
        schedule();
    });
    hero.addEventListener('focusin', () => {
        focused = true;
        schedule();
    });
    hero.addEventListener('focusout', event => {
        focused = hero.contains(event.relatedTarget);
        schedule();
    });
    document.addEventListener('visibilitychange', schedule);
    reducedMotion.addEventListener('change', event => {
        if (event.matches) paused = true;
        updateToggle();
        schedule();
    });

    updateToggle();
    schedule();
})();
