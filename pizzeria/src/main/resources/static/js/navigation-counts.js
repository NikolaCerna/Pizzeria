(() => {
    const badge = document.querySelector('[data-order-nav-count]');
    if (!badge || !window.fetch) return;
    let pending = false;

    async function refresh() {
        if (pending || document.hidden) return;
        pending = true;
        try {
            const response = await fetch(badge.dataset.countUrl, {
                credentials: 'same-origin', cache: 'no-store',
                headers: { Accept: 'application/json' }
            });
            if (!response.ok || response.redirected) return;
            const { count } = await response.json();
            if (!Number.isSafeInteger(count) || count < 0) return;
            if (badge.textContent !== String(count)) badge.textContent = String(count);
            badge.hidden = count === 0;
        } catch (error) {
            // Keep the last known value if a background request fails.
        } finally {
            pending = false;
        }
    }

    setInterval(refresh, 15000);
    window.addEventListener('pageshow', refresh);
    document.addEventListener('order-seen', refresh);
    document.addEventListener('visibilitychange', refresh);
})();
