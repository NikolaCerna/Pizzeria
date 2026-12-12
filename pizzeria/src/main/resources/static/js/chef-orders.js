(() => {

    let results = document.getElementById("chef-order-results");

    const filters = document.getElementById("chef-order-filters");

    const status = document.getElementById("chef-refresh-status");

    if (!results || !filters || !status || !window.fetch) {
        return;
    }

    let pending = false;
    let submitting = false;

    const INTERVAL = 15000;

    status.hidden = false;
    status.textContent = "Automatická aktualizácia každých 15 sekúnd";

    function isInteracting() {

        return filters.contains(document.activeElement)
            || results.contains(document.activeElement)
            || document.querySelector("dialog[open]");
    }

    async function refreshOrders() {

        if (pending
            || submitting
            || document.hidden
            || isInteracting()) {

            return;
        }

        pending = true;

        const url = new URL(window.location.href);

        url.searchParams.set("fragment", "true");

        try {

            const response = await fetch(url, {
                method: "GET",
                credentials: "same-origin",
                cache: "no-store",
                headers: {
                    Accept: "text/html"
                }
            });

            if (!response.ok) {
                throw new Error("HTTP " + response.status);
            }

            const responseUrl = new URL(response.url);

            if (responseUrl.pathname !== url.pathname) {
                throw new Error("Neočakávané presmerovanie.");
            }

            const html = await response.text();

            const documentFragment = new DOMParser()
                .parseFromString(html, "text/html");

            const replacement = documentFragment
                .getElementById("chef-order-results");

            if (!replacement) {
                throw new Error("Chýba fragment objednávok.");
            }

            if (submitting || document.hidden || isInteracting()) {
                return;
            }

            if (results.textContent !== replacement.textContent) {

                const next = document.importNode(
                    replacement,
                    true
                );

                results.replaceWith(next);

                results = next;
            }

            responseUrl.searchParams.delete("fragment");

            if (response.redirected) {
                history.replaceState(
                    history.state,
                    "",
                    responseUrl
                );
            }

            status.textContent =
                "Aktualizované o " +
                new Date().toLocaleTimeString("sk-SK");

        } catch (error) {

            status.textContent =
                "Aktualizácia sa nepodarila. Skúsime znova.";

        } finally {

            pending = false;
        }
    }

    document.addEventListener("submit", event => {

        if (results.contains(event.target)
            || filters.contains(event.target)) {

            submitting = true;
        }
    });

    document.addEventListener(
        "visibilitychange",
        refreshOrders
    );

    window.addEventListener("pageshow", () => {
        submitting = false;
        refreshOrders();
    });

    setInterval(refreshOrders, INTERVAL);

})();