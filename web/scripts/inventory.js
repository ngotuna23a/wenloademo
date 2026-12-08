(() => {
    const editor = document.querySelector('#gallery-editor');
    const field = document.querySelector('textarea[name=gallery]');
    const list = editor.querySelector('ol');
    const choice = editor.querySelector('select');
    const add = editor.querySelector('#add-asset');
    let paths = field.value.split(/\r?\n/).filter(Boolean);
    const allowed = new Set(Array.from(choice.options, option => option.value));
    const uploaded = /^media\?name=[a-f0-9-]{36}\.(jpg|png|webp)$/;
    if (paths.some(path => !allowed.has(path) && !uploaded.test(path))) return;
    function draw() {
        list.replaceChildren();
        paths.forEach((path, index) => {
            const row = document.createElement('li');
            const image = document.createElement('img');
            image.src = editor.dataset.root + '/' + path;
            image.alt = index === 0 ? 'Ảnh bìa' : 'Ảnh ' + (index + 1);
            const label = document.createElement('span');
            label.textContent = (index === 0 ? 'Ảnh bìa · ' : '') + (uploaded.test(path) ? 'Ảnh tải lên' : path.substring(7));
            row.append(image, label);
            const controls = document.createElement('div');
            controls.className = 'image-controls';
            for (const [text, action] of [['Lên', -1], ['Xuống', 1], ['Bỏ', 0]]) {
                const button = document.createElement('button');
                button.type = 'button';
                button.textContent = text;
                button.className = action === 0 ? 'image-remove' : 'image-move';
                button.setAttribute('aria-label', text + ' ảnh ' + (index + 1));
                button.disabled = index + action < 0 || index + action >= paths.length || (action === 0 && paths.length === 1);
                button.onclick = () => {
                    paths.splice(index, 1);
                    if (action) paths.splice(index + action, 0, path);
                    draw();
                };
                controls.append(button);
            }
            row.append(controls);
            list.append(row);
        });
        field.value = paths.join('\n');
        for (const option of choice.options) option.disabled = paths.includes(option.value);
        choice.selectedIndex = Array.from(choice.options).findIndex(option => !option.disabled);
        add.disabled = choice.selectedIndex < 0;
    }
    add.onclick = () => {
        if (allowed.has(choice.value) && !paths.includes(choice.value)) paths.push(choice.value);
        draw();
    };
    const form = field.form;
    const reason = form.elements.reason;
    function stockChanged() {
        reason.required = Number(form.elements.stock.value) !== Number(form.elements.originalStock.value);
    }
    form.elements.stock.addEventListener('input',stockChanged);
    stockChanged();
    const upload = editor.querySelector('#upload-image');
    const status = editor.querySelector('#upload-status');
    const submit = form.querySelector('button[type=submit]');
    upload.addEventListener('change', async () => {
        const file = upload.files[0];
        if (!file) return;
        if (file.size > 5 * 1024 * 1024) {
            status.textContent = 'Ảnh quá 5 MB. Hãy chọn ảnh nhỏ hơn.';
            upload.value = '';
            return;
        }
        const body = new FormData();
        body.append('csrfToken', form.elements.csrfToken.value);
        body.append('image', file);
        upload.disabled = submit.disabled = true;
        status.textContent = 'Đang tải ảnh…';
        try {
            const response = await fetch(editor.dataset.root + '/admin/upload', {method: 'POST', body});
            if (!response.ok) throw new Error();
            const result = await response.json();
            if (!uploaded.test(result.path)) throw new Error();
            paths.push(result.path);
            draw();
            status.textContent = 'Đã thêm ảnh vào thư viện sản phẩm.';
        } catch (_) { status.textContent = 'Tải ảnh thất bại. Kiểm tra định dạng, kích thước và thử lại.'; }
        finally { upload.disabled = submit.disabled = false; upload.value = ''; }
    });
    draw();
    document.querySelector('#gallery-paths').hidden = true;
    editor.hidden = false;
})();
(() => {
    const form = document.querySelector('.edit-form');
    if (!form) return;
    const money = new Intl.NumberFormat('vi-VN', {style: 'currency', currency: 'VND'});
    function price() {
        const original = Number(form.elements.price.value);
        const discount = Number(form.elements.discountPercent.value);
        form.querySelector('[data-price-preview]').textContent = form.elements.price.validity.valid && form.elements.discountPercent.validity.valid
            ? money.format(Math.floor(original * (100 - discount) / 100)) : 'Kiểm tra giá và mức giảm';
    }
    form.elements.price.addEventListener('input', price);
    form.elements.discountPercent.addEventListener('input', price);
    price();
    const source = form.elements.specs;
    const editor = form.querySelector('[data-specs-editor]');
    const rows = editor.querySelector('[data-specs-rows]');
    const values = source.value.split(/\r?\n/).filter(Boolean).map(line => {
        const split = line.indexOf(':');
        return split > 0 ? [line.slice(0, split).trim(), line.slice(split + 1).trim()] : null;
    });
    if (values.some(value => !value)) return;
    function sync() {
        source.value = [...rows.children].map(row => [...row.querySelectorAll('input')].map(input => input.value.trim()).join(': ')).join('\n');
        rows.querySelector('input')?.setCustomValidity(source.value.length > 6000 ? 'Thông số tối đa 6000 ký tự.' : '');
    }
    function add(value = ['', '']) {
        const row = document.createElement('div'); row.className = 'spec-editor-row';
        ['Tên thông số', 'Giá trị'].forEach((text, index) => {
            const label = document.createElement('label'); label.textContent = text;
            const input = document.createElement('input'); input.required = true; input.value = value[index]; input.maxLength = 6000;
            if (index === 0) input.pattern = '[^:]+';
            input.addEventListener('input', sync); label.append(input); row.append(label);
        });
        const remove = document.createElement('button'); remove.type = 'button'; remove.className = 'button spec-remove'; remove.textContent = 'Xóa';
        remove.onclick = () => { row.remove(); if (!rows.children.length) add(); sync(); };
        row.append(remove); rows.append(row);
    }
    values.forEach(value => add(value));
    if (!values.length) add();
    editor.querySelector('[data-add-spec]').onclick = () => { add(); rows.lastElementChild.querySelector('input').focus(); };
    form.addEventListener('submit', event => {
        sync();
        if (source.value.length > 6000) { event.preventDefault(); alert('Thông số tối đa 6000 ký tự.'); }
    });
    source.required = false;
    form.querySelector('[data-specs-fallback]').hidden = true;
    editor.hidden = false;
})();
