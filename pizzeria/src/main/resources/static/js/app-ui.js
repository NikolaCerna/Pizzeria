document.querySelectorAll('[data-dismiss-parent]').forEach((button) => {
    button.addEventListener('click', () => {
        const selector = button.dataset.dismissParent;
        const parent = selector ? button.closest(selector) : button.parentElement;
        parent?.remove();
    });
});

const confirmDialog = document.getElementById('delete-address-dialog');
if (confirmDialog) {
    const title = confirmDialog.querySelector('#confirm-dialog-title');
    const description = confirmDialog.querySelector('#confirm-dialog-description');
    const confirmButton = confirmDialog.querySelector('.confirm-dialog__confirm');
    let pendingForm = null;

    document.querySelectorAll('form[data-confirm-submit]').forEach((form) => {
        form.addEventListener('submit', (event) => {
            event.preventDefault();
            pendingForm = form;
            title.textContent = form.dataset.confirmTitle || 'Naozaj pokračovať?';
            description.textContent = form.dataset.confirmDescription || 'Táto akcia sa vykoná po potvrdení.';
            confirmButton.textContent = form.dataset.confirmButton || 'Potvrdiť';
            confirmDialog.showModal();
        });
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
