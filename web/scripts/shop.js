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
        let total = 0;
        selected.forEach(input => {
            const row = input.closest('[data-item-id]');
            const quantity = Number(row.querySelector('input[type="number"]').value);
            total += Number(row.dataset.price) * quantity;
        });
        document.getElementById('selected-count').textContent = String(selected.length);
        document.getElementById('total-amount').textContent = currency.format(total);
        selectAll.checked = selected.length === selectedInputs.length;
        selectAll.indeterminate = selected.length > 0 && selected.length < selectedInputs.length;
        checkoutButton.disabled = isUpdating || selected.length === 0;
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
            const quantity = Math.max(1, Math.min(Number(input.max), current + Number(button.dataset.cartStep)));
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
                if (!response.ok) throw new Error('Update rejected');
                const persisted = await response.json();
                if (!Number.isInteger(persisted.quantity) || persisted.quantity !== quantity) {
                    throw new Error('Unexpected quantity response');
                }
                input.value = String(persisted.quantity);
                document.getElementById('subtotal-value-' + row.dataset.itemId).textContent =
                    currency.format(Number(row.dataset.price) * persisted.quantity);
            } catch (error) {
                feedback.textContent = 'Chưa thể lưu số lượng. Hãy thử lại hoặc tải lại trang để đồng bộ giỏ hàng.';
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