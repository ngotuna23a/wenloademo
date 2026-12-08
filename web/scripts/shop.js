'use strict';

const currency = new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' });

// Detail controls retain native input validation when a quantity is typed directly.
document.querySelectorAll('[data-detail-step]').forEach(button => {
    button.addEventListener('click', () => {
        const input = document.getElementById('detail-quantity');
        const current = Number.parseInt(input.value, 10) || 1;
        input.value = Math.max(1, Math.min(Number(input.max), current + Number(button.dataset.detailStep)));
    });
});

const checkoutForm = document.getElementById('checkout-form');
if (checkoutForm) {
    const selectAll = document.getElementById('select-all');
    const selectedInputs = Array.from(checkoutForm.querySelectorAll('[name="selected_items"]'));
    const checkoutButton = checkoutForm.querySelector('.checkout-button');
    const feedback = document.getElementById('cart-feedback');
    let isUpdating = false;

    function updateSummary() {
        const selected = selectedInputs.filter(input => input.checked);
        let total = 0, originalTotal = 0, units = 0;
        selected.forEach(input => {
            const row = input.closest('[data-item-id]');
            const quantity = Number(row.querySelector('input[type="number"]').value);
            units += quantity;
            total += Number(row.dataset.price) * quantity;
            originalTotal += Number(row.dataset.originalPrice) * quantity;
        });
        document.getElementById('selected-count').textContent = `${selected.length} loại · ${units} sản phẩm`;
        const allUnits = selectedInputs.reduce((sum, input) => sum + Number(input.closest('[data-item-id]').querySelector('input[type=number]').value), 0);
        document.querySelector('.cart-page .result-count').textContent = `${selectedInputs.length} loại · ${allUnits} sản phẩm`;
        document.getElementById('total-amount').textContent = currency.format(total);
        document.getElementById('original-amount').textContent = currency.format(originalTotal);
        document.getElementById('saved-amount').textContent = currency.format(originalTotal - total);
        selectAll.checked = selected.length === selectedInputs.length;
        selectAll.indeterminate = selected.length > 0 && selected.length < selectedInputs.length;
        const invalid = selected.some(input => {
            const row = input.closest('[data-item-id]');
            const quantity = row.querySelector('input[type=number]');
            return Number(quantity.value) > Number(quantity.max);
        });
        checkoutButton.disabled = isUpdating || selected.length === 0 || invalid;
        checkoutForm.querySelectorAll('[data-cart-step]').forEach(button => {
            const input = button.closest('[data-item-id]').querySelector('input[type=number]');
            button.disabled = isUpdating || (Number(button.dataset.cartStep) > 0
                ? Number(input.value) >= Number(input.max) : Number(input.value) <= 1);
        });
    }

    selectAll.addEventListener('change', () => {
        selectedInputs.forEach(input => { input.checked = selectAll.checked; });
        updateSummary();
    });
    selectedInputs.forEach(input => input.addEventListener('change', updateSummary));

    checkoutForm.querySelectorAll('[data-cart-step]').forEach(button => {
        button.addEventListener('click', async () => {
            if (isUpdating) return;
            const row = button.closest('[data-item-id]');
            const input = row.querySelector('input[type="number"]');
            const current = Number(input.value);
            const quantity = Number(button.dataset.cartStep) < 0 ? Math.max(1, current - 1)
                : Math.max(1, Math.min(Number(input.max), current + 1));
            if (quantity === current) return;
            const controls = checkoutForm.querySelectorAll('.qty-btn, .delete-button');
            isUpdating = true;
            feedback.hidden = true;
            controls.forEach(control => { control.disabled = true; });
            row.setAttribute('aria-busy', 'true');
            updateSummary();
            try {
                const body = new URLSearchParams({
                    action: 'update',
                    id: row.dataset.itemId,
                    quantity: String(quantity),
                    csrfToken: checkoutForm.querySelector('[name="csrfToken"]').value
                });
                const response = await fetch('products', {
                    method: 'POST',
                    headers: { Accept: 'application/json' },
                    body,
                    credentials: 'same-origin'
                });
                const persisted = await response.json();
                if (response.status === 409 && Number.isInteger(persisted.stock)) {
                    input.max = String(persisted.stock);
                    row.querySelector('[data-cart-stock]').textContent = 'Chỉ còn ' + persisted.stock + ' sản phẩm';
                    throw new Error('Tồn kho vừa thay đổi. Chỉ còn ' + persisted.stock + ' sản phẩm. Vui lòng giảm số lượng hoặc bỏ chọn.');
                }
                if (!response.ok) throw new Error('Chưa thể lưu số lượng. Vui lòng thử lại.');
                if (!Number.isInteger(persisted.quantity) || persisted.quantity !== quantity) {
                    throw new Error('Unexpected quantity response');
                }
                input.value = String(persisted.quantity);
                if (Number.isInteger(persisted.count)) document.querySelectorAll('.cart-count').forEach(badge => { badge.textContent = String(persisted.count); });
                if (Number.isInteger(persisted.stock)) {
                    input.max = String(persisted.stock);
                    row.querySelector('[data-cart-stock]').textContent = 'Chỉ còn ' + persisted.stock + ' sản phẩm';
                }
                document.getElementById('subtotal-value-' + row.dataset.itemId).textContent =
                    currency.format(Number(row.dataset.price) * persisted.quantity);
            } catch (error) {
                feedback.textContent = error.message.startsWith('Tồn kho vừa thay đổi') ? error.message
                    : 'Chưa thể lưu số lượng. Hãy thử lại hoặc tải lại trang để đồng bộ giỏ hàng.';
                feedback.hidden = false;
            } finally {
                isUpdating = false;
                row.removeAttribute('aria-busy');
                controls.forEach(control => { control.disabled = false; });
                updateSummary();
            }
        });
    });

    checkoutForm.addEventListener('submit', event => {
        if (isUpdating || !selectedInputs.some(input => input.checked)) event.preventDefault();
    });
    updateSummary();
}
// Add to cart keeps the current product and gallery in view.
const purchaseForm = document.querySelector('.purchase-form');
if (purchaseForm) {
    const toast = document.querySelector('.cart-toast');
    const feedback = document.querySelector('.purchase-feedback');
    let toastTimer;
    function showCartToast() {
        clearTimeout(toastTimer);
        toast.hidden = true;
        // Restart the CSS expiry even when another successful add arrives early.
        void toast.offsetWidth;
        toast.hidden = false;
        toastTimer = setTimeout(() => { toast.hidden = true; }, 2000);
    }
    if (toast.hasAttribute('data-show-toast')) showCartToast();
    window.addEventListener('pageshow', event => {
        if (event.persisted) toast.hidden = true;
    });
    purchaseForm.addEventListener('submit', async event => {
        if (event.submitter?.value === 'buy') return;
        event.preventDefault();
        const body = new URLSearchParams(new FormData(purchaseForm));
        body.set('action', 'add');
        const buttons = purchaseForm.querySelectorAll('button[type="submit"]');
        buttons.forEach(button => { button.disabled = true; });
        feedback.hidden = true;
        try {
            const response = await fetch(purchaseForm.getAttribute('action'), {
                method: 'POST', headers: { Accept: 'application/json' }, body
            });
            if (!response.ok) throw new Error(response.status === 409
                ? 'Giỏ hàng vừa thay đổi. Vui lòng tải lại trang.'
                : 'Chưa thêm được vào giỏ hàng. Vui lòng thử lại.');
            const result = await response.json();
            document.querySelectorAll('.cart-count').forEach(badge => { badge.textContent = String(result.count); });
            showCartToast();
        } catch (error) {
            feedback.textContent = error.message;
            feedback.hidden = false;
        } finally {
            buttons.forEach(button => { button.disabled = false; });
        }
    });
}
