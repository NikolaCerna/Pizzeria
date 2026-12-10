(() => {
    const prefix = 'pizzeria-checkout-address:';
    const completed = document.querySelector('[data-completed-checkout]');
    if (completed) {
        try {
            sessionStorage.removeItem(prefix + completed.dataset.completedCheckout);
        } catch (error) {
            // Storage can be disabled by the browser.
        }
    }

    const form = document.querySelector('[data-checkout-draft]');
    if (!form) {
        return;
    }

    const select = form.querySelector('#addressId');
    const unavailable = form.querySelector('#checkout-address-unavailable');
    const key = prefix + form.dataset.checkoutDraft;

    function rememberAddress() {
        if (!select) {
            return;
        }
        try {
            sessionStorage.setItem(key, select.value);
        } catch (error) {
            // Checkout still works without browser storage.
        }
    }

    if (select) {
        if (form.dataset.preferServerSelection === 'true') {
            // A newly created address or a server-validated form takes precedence.
            rememberAddress();
        } else {
            try {
                const saved = sessionStorage.getItem(key);
                if (saved !== null) {
                    const available = Array.from(select.options).some(option => option.value === saved);
                    select.value = available ? saved : '';
                    window.refreshPizzeriaSelects?.(form);
                    if (!available && unavailable) {
                        unavailable.hidden = false;
                    }
                }
            } catch (error) {
                // The server-rendered default remains usable.
            }
        }
        select.addEventListener('change', () => {
            if (unavailable) {
                unavailable.hidden = true;
            }
            rememberAddress();
        });
        form.addEventListener('submit', rememberAddress);
    }

    // Browser Back can restore old HTML from its back-forward cache.
    // Reload only such a cached checkout, not a regular fresh navigation.
    window.addEventListener('pageshow', event => {
        if (event.persisted) {
            window.location.replace(form.action);
        }
    });
})();
