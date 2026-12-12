document.querySelectorAll('[data-dismiss-parent]').forEach((button) => {
    button.addEventListener('click', () => {
        const selector = button.dataset.dismissParent;
        const parent = selector ? button.closest(selector) : button.parentElement;
        parent?.remove();
    });
});

const confirmDialog = document.querySelector('dialog.confirm-dialog');
if (confirmDialog) {
    const title = confirmDialog.querySelector('#confirm-dialog-title');
    const description = confirmDialog.querySelector('#confirm-dialog-description');
    const confirmButton = confirmDialog.querySelector('.confirm-dialog__confirm');
    let pendingForm = null;

    document.addEventListener('submit', (event) => {
        const form = event.target;
        if (!(form instanceof HTMLFormElement) || !form.matches('[data-confirm-submit]')) return;
        event.preventDefault();
        if (confirmDialog.open) return;
        pendingForm = form;
        title.textContent = form.dataset.confirmTitle || 'Naozaj pokračovať?';
        description.textContent = form.dataset.confirmDescription || 'Táto akcia sa vykoná po potvrdení.';
        confirmButton.textContent = form.dataset.confirmButton || 'Potvrdiť';
        confirmDialog.returnValue = 'cancel';
        confirmDialog.showModal();
    });

    confirmDialog.addEventListener('close', () => {
        if (confirmDialog.returnValue === 'confirm' && pendingForm) {
            pendingForm.submit();
        }
        pendingForm = null;
    });

    confirmDialog.addEventListener('click', (event) => {
        const rect = confirmDialog.getBoundingClientRect();
        const inDialog = rect.top <= event.clientY
            && event.clientY <= rect.top + rect.height
            && rect.left <= event.clientX
            && event.clientX <= rect.left + rect.width;

        if (!inDialog) {
            confirmDialog.close('cancel');
        }
    });
}

// A capturing listener also handles images inserted later by the menu AJAX request.
function applyPizzaImageFallback(image) {
    if (!(image instanceof HTMLImageElement) || !image.dataset.pizzaFallback) {
        return;
    }

    const fallback = image.dataset.pizzaFallback;
    // Remove the marker first so a missing placeholder cannot cause an error loop.
    delete image.dataset.pizzaFallback;
    if (image.getAttribute('src') !== fallback) {
        image.src = fallback;
    }
}

function initializePizzaImageFallbacks(root) {
    root.querySelectorAll('img[data-pizza-fallback]').forEach((image) => {
        if (image.complete && image.naturalWidth === 0) {
            applyPizzaImageFallback(image);
        }
    });
}

document.addEventListener('error', (event) => {
    applyPizzaImageFallback(event.target);
}, true);

// A broken image may have finished loading before the deferred script started.
initializePizzaImageFallbacks(document);
