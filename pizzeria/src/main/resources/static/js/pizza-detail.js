// The size cards and the native select represent the same form field.
// This total is only a preview; CartService calculates the actual price.
const pizzaOrderForm = document.querySelector('.pizza-order-form');

if (pizzaOrderForm) {
    const variantSelect = pizzaOrderForm.querySelector('#variantId');
    const quantity = pizzaOrderForm.querySelector('#quantity');
    const total = pizzaOrderForm.querySelector('[data-pizza-order-total]');
    const totalPrice = total.querySelector('[data-pizza-total-price]');
    const pickers = document.querySelectorAll('[data-variant-picker]');
    const currencyFormat = new Intl.NumberFormat('sk-SK', {
        style: 'currency',
        currency: 'EUR'
    });

    function updatePizzaSelection() {
        pickers.forEach((picker) => {
            const selected = picker.dataset.variantId === variantSelect.value;
            picker.setAttribute('aria-pressed', String(selected));
            picker.closest('.pizza-variant-card').classList.toggle('is-selected', selected);
        });

        const option = variantSelect.selectedOptions[0];
        const unitPrice = Number(option?.dataset.unitPrice);
        const count = quantity.valueAsNumber;
        const valid = option && option.dataset.unitPrice !== undefined &&
            Number.isFinite(unitPrice) && Number.isInteger(count) &&
            count >= Number(quantity.min) && count <= Number(quantity.max);

        total.hidden = !valid;
        if (valid) {
            // Work in cents to avoid floating-point rounding in the preview.
            const cents = Math.round(unitPrice * 100) * count;
            totalPrice.textContent = currencyFormat.format(cents / 100);
        }
    }

    pickers.forEach((picker) => {
        picker.hidden = false;
        picker.closest('.pizza-variant-card').classList.add('is-selectable');
        picker.addEventListener('click', () => {
            variantSelect.value = picker.dataset.variantId;
            variantSelect.dispatchEvent(new Event('change', { bubbles: true }));
        });
    });

    variantSelect.addEventListener('change', updatePizzaSelection);
    quantity.addEventListener('input', updatePizzaSelection);

    // cart.js updates the number field when the plus/minus button is clicked.
    // The click bubbles here after that handler, so no change to cart.js is needed.
    pizzaOrderForm.addEventListener('click', (event) => {
        if (event.target.closest('[data-quantity-step]')) {
            updatePizzaSelection();
        }
    });

    window.addEventListener('pageshow', updatePizzaSelection);
    updatePizzaSelection();
}
