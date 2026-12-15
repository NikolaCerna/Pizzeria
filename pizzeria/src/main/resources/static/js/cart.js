// Native number fields remain usable even when JavaScript is disabled.
document.querySelectorAll('[data-quantity-control]').forEach((control) => {
    const input = control.querySelector('input[type="number"]');
    const buttons = control.querySelectorAll('[data-quantity-step]');
    if (!input) {
        return;
    }

    function updateButtons() {
        const value = input.valueAsNumber;
        buttons.forEach((button) => {
            const step = Number(button.dataset.quantityStep);
            button.disabled = Number.isFinite(value) &&
                (step < 0 ? value <= Number(input.min) : value >= Number(input.max));
        });
    }

    buttons.forEach((button) => {
        button.hidden = false;
        button.addEventListener('click', () => {
            const step = Number(button.dataset.quantityStep);
            const current = Number.isFinite(input.valueAsNumber) ? input.valueAsNumber : 1;
            input.value = Math.max(Number(input.min), Math.min(Number(input.max), Math.trunc(current) + step));
            updateButtons();
        });
    });
    input.addEventListener('input', updateButtons);
    updateButtons();
});


// Quantity forms work as ordinary POST forms without JavaScript.
// With JavaScript, render the server's updated cart without a full page reload.
const cartPage = document.querySelector('.cart-page');
if (cartPage && window.fetch && window.DOMParser) {
    let updating = false;

    cartPage.addEventListener('submit', async (event) => {
        const form = event.target;
        if (!form.matches('.cart-quantity-form')) {
            // Avoid removing an item while its quantity is being updated.
            if (updating) {
                event.preventDefault();
            }
            return;
        }
        const submitter = event.submitter;
        if (!submitter || submitter.name !== 'quantity') {
            return;
        }
        event.preventDefault();
        if (updating) {
            return;
        }

        // The normal Thymeleaf form includes the CSRF token.
        const data = new URLSearchParams(new FormData(form));
        data.set('quantity', submitter.value);
        const focusId = submitter.id;
        const enabledButtons = Array.from(cartPage.querySelectorAll('button:not(:disabled)'));
        const error = cartPage.querySelector('.cart-update-error');
        error.hidden = true;
        updating = true;
        cartPage.setAttribute('aria-busy', 'true');
        enabledButtons.forEach((button) => { button.disabled = true; });

        try {
            const response = await fetch(form.action, {
                method: 'POST',
                body: data,
                credentials: 'same-origin',
                cache: 'no-store'
            });
            const nextPage = new DOMParser().parseFromString(await response.text(), 'text/html');
            const nextCart = nextPage.querySelector('.cart-content');
            const nextCount = nextPage.querySelector('.cart-nav-link[href$="/customer/cart"] .cart-nav-count');
            if (!nextCart && response.redirected && new URL(response.url).origin === location.origin) {
                location.assign(response.url);
                return;
            }
            if (!response.ok || !nextCart || !nextCount) {
                throw new Error('Cart update failed');
            }

            // Use authoritative values and validation messages from the server.
            // Event delegation on cartPage stays active after replacing its contents.
            // Keep the shared confirmation dialog mounted across quantity updates.
            cartPage.querySelector('.cart-content').innerHTML = nextCart.innerHTML;
            const count = document.querySelector('.cart-nav-link[href$="/customer/cart"] .cart-nav-count');
            if (count) {
                count.textContent = nextCount.textContent;
                count.hidden = nextCount.hidden;
            }
            if (!cartPage.querySelector('.field-error')) {
                cartPage.querySelector('.cart-update-status').textContent = 'Množstvo bolo upravené.';
            }
            const focusButton = document.getElementById(focusId);
            if (focusButton && !focusButton.disabled) {
                focusButton.focus({ preventScroll: true });
            } else if (focusButton) {
                focusButton.closest('.quantity-control')?.querySelector('button:not(:disabled)')?.focus({ preventScroll: true });
            }
        } catch (exception) {
            // A network failure may occur even after the database has been updated.
            // Do not automatically retry or guess the new quantity.
            error.textContent = 'Zmenu sa nepodarilo overiť. Obnovte stránku a skontrolujte košík.';
            error.hidden = false;
        } finally {
            enabledButtons.forEach((button) => { button.disabled = false; });
            cartPage.removeAttribute('aria-busy');
            updating = false;
        }
    });
}
