(() => {
    let status = document.getElementById('home-order-status');
    if (!status || !window.fetch) return;
    let pending = false;

    async function refresh() {
        if (pending || document.hidden || status.contains(document.activeElement)) return;
        pending = true;
        try {
            const response = await fetch(status.dataset.statusUrl, { credentials: 'same-origin', cache: 'no-store' });
            if (!response.ok || response.redirected) return;
            const html = new DOMParser().parseFromString(await response.text(), 'text/html');
            const next = html.querySelector('#home-order-status');
            if (next && next.innerHTML !== status.innerHTML && !status.contains(document.activeElement)) {
                const replacement = document.importNode(next, true);
                status.replaceWith(replacement);
                status = replacement;
            }
        } catch (error) {
            // Preserve the last known order status if the server is temporarily unavailable.
        } finally {
            pending = false;
        }
    }

    setInterval(refresh, 15000);
    window.addEventListener('pageshow', refresh);
    document.addEventListener('visibilitychange', refresh);
})();
