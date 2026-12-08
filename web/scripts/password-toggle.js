(() => {
    document.querySelectorAll('input[type="password"]').forEach(input => {
        const field = document.createElement('span');
        field.className = 'password-field';
        input.before(field);
        field.append(input);
        const toggle = document.createElement('button');
        const fieldLabel = input.labels?.[0]?.textContent.trim().toLowerCase() || 'mật khẩu';
        toggle.type = 'button';
        toggle.className = 'password-toggle';
        toggle.textContent = 'Hiện';
        toggle.setAttribute('aria-label', `Hiện ${fieldLabel}`);
        toggle.setAttribute('aria-pressed', 'false');
        toggle.addEventListener('click', () => {
            const visible = input.type === 'password';
            input.type = visible ? 'text' : 'password';
            toggle.textContent = visible ? 'Ẩn' : 'Hiện';
            toggle.setAttribute('aria-label', `${visible ? 'Ẩn' : 'Hiện'} ${fieldLabel}`);
            toggle.setAttribute('aria-pressed', String(visible));
        });
        field.append(toggle);
    });
})();
