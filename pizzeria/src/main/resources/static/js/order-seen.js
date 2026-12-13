(() => {
    const form = document.querySelector('[data-order-seen]');
    if (!form || !window.fetch) return;

    fetch(form.action, {
        method: 'POST',
        credentials: 'same-origin',
        body: new URLSearchParams(new FormData(form)),
        headers: { Accept: 'application/json' }
    }).then(response => {
        if (response.status === 204 && !response.redirected) {
            document.dispatchEvent(new Event('order-seen'));
        }
    }).catch(() => {
        // Keep the notification unread if acknowledgement fails.
    });
})();
