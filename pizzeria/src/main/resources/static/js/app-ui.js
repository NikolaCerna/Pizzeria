document.querySelectorAll('[data-dismiss-parent]').forEach((button) => {
    button.addEventListener('click', () => {
        const selector = button.dataset.dismissParent;
        const parent = selector ? button.closest(selector) : button.parentElement;
        parent?.remove();
    });
});

// Successful actions are transient; errors stay until dismissed.
document.querySelectorAll('.flash-success').forEach((flash) => {
    let timer;
    function schedule() {
        clearTimeout(timer);
        timer = setTimeout(() => {
            if (!flash.matches(':hover') && !flash.contains(document.activeElement)) {
                flash.remove();
            }
        }, 6000);
    }
    flash.addEventListener('mouseenter', () => clearTimeout(timer));
    flash.addEventListener('mouseleave', schedule);
    flash.addEventListener('focusin', () => clearTimeout(timer));
    flash.addEventListener('focusout', schedule);
    schedule();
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

// Native details keeps the management menu usable without JavaScript.
const managementMenu = document.querySelector('.nav-management');
if (managementMenu) {
    const popup = managementMenu.querySelector('.nav-management-menu');
    function positionMenu() {
        if (!managementMenu.open || !popup) return;
        popup.style.transform = '';
        const rect = popup.getBoundingClientRect();
        const adjustment = rect.left < 12 ? 12 - rect.left
            : Math.min(0, window.innerWidth - 12 - rect.right);
        if (adjustment) popup.style.transform = `translateX(${adjustment}px)`;
    }
    managementMenu.addEventListener('toggle', positionMenu);
    window.addEventListener('resize', positionMenu);
    document.addEventListener('click', event => {
        if (!managementMenu.contains(event.target)) managementMenu.open = false;
    });
    document.addEventListener('keydown', event => {
        if (event.key === 'Escape' && managementMenu.open) {
            managementMenu.open = false;
            managementMenu.querySelector('summary').focus();
        }
    });
}
