(() => {
    const editor = document.querySelector('#gallery-editor');
    const field = document.querySelector('textarea[name=gallery]');
    const list = editor.querySelector('ol');
    const choice = editor.querySelector('select');
    const add = editor.querySelector('#add-asset');
    let paths = field.value.split(/\r?\n/).filter(Boolean);
    const allowed = new Set(Array.from(choice.options, option => option.value));
    if (paths.some(path => !allowed.has(path))) return;
    function draw() {
        list.replaceChildren();
        paths.forEach((path, index) => {
            const row = document.createElement('li');
            const image = document.createElement('img');
            image.src = editor.dataset.root + '/' + path;
            image.alt = index === 0 ? 'Ảnh bìa' : 'Ảnh ' + (index + 1);
            const label = document.createElement('span');
            label.textContent = (index === 0 ? 'Ảnh bìa · ' : '') + path.substring(7);
            row.append(image, label);
            for (const [text, action] of [['Lên', -1], ['Xuống', 1], ['Bỏ', 0]]) {
                const button = document.createElement('button');
                button.type = 'button';
                button.textContent = text;
                button.setAttribute('aria-label', text + ' ảnh ' + (index + 1));
                button.disabled = index + action < 0 || index + action >= paths.length || (action === 0 && paths.length === 1);
                button.onclick = () => {
                    paths.splice(index, 1);
                    if (action) paths.splice(index + action, 0, path);
                    draw();
                };
                row.append(button);
            }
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
    draw();
    document.querySelector('#gallery-paths').hidden = true;
    editor.hidden = false;
})();
