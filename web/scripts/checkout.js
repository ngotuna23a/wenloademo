(() => {
    const choices = document.querySelectorAll('[name="paymentMethod"]');
    const instructions = document.querySelector('[data-bank-instructions]');
    if (!instructions) return;
    function update() {
        instructions.hidden = document.querySelector('[name="paymentMethod"]:checked')?.value !== 'BANK_TRANSFER';
    }
    choices.forEach(choice => choice.addEventListener('change', update));
    update();
})();
