(() => {
    const form = document.getElementById('order-filters');
    let results = document.getElementById('order-results');
    const submit = document.getElementById('order-filter-submit');
    const error = document.getElementById('order-filter-error');
    if (!form || !results || !submit || !error || !window.fetch || !window.AbortController) return;

    let timer;
    let request;
    let revision = 0;
    submit.hidden = true;

    function invalidate() {
        clearTimeout(timer);
        request?.abort();
        return ++revision;
    }

    function filterUrl() {
        const url = new URL(form.action, location.href);
        url.search = new URLSearchParams(new FormData(form)).toString();
        return url;
    }

    function syncFields(url) {
        form.elements.search.value = url.searchParams.get('search') || '';
        form.elements.status.value = url.searchParams.get('status') || '';
        form.elements.sort.value = url.searchParams.get('sort') || 'priority';
        if (!form.elements.sort.value) form.elements.sort.value = 'priority';
        window.refreshPizzeriaSelects?.(form);
    }

    async function load(url, mode = 'replace') {
        const current = invalidate();
        const controller = new AbortController();
        request = controller;
        const fragmentUrl = new URL(url);
        fragmentUrl.searchParams.set('fragment', 'true');
        results.setAttribute('aria-busy', 'true');
        error.hidden = true;
        try {
            const response = await fetch(fragmentUrl, { credentials: 'same-origin', signal: controller.signal });
            if (!response.ok) throw new Error('HTTP ' + response.status);
            const page = new DOMParser().parseFromString(await response.text(), 'text/html');
            const replacement = page.querySelector('#order-results');
            if (!replacement) throw new Error('Missing order results');
            if (current !== revision) return;
            const next = document.importNode(replacement, true);
            results.replaceWith(next);
            results = next;
            const canonical = new URL(response.url || url);
            canonical.searchParams.delete('fragment');
            if (mode === 'push') history.pushState(history.state, '', canonical);
            else if (mode === 'replace') history.replaceState(history.state, '', canonical);
            else if (canonical.href !== location.href) history.replaceState(history.state, '', canonical);
            if (mode === 'push') results.scrollIntoView({ block: 'start' });
            submit.hidden = true;
        } catch (exception) {
            if (current !== revision || exception.name === 'AbortError') return;
            error.textContent = 'Objednávky sa nepodarilo aktualizovať. Skúste to znova.';
            error.hidden = false;
            submit.hidden = false;
        } finally {
            if (current === revision) {
                results.setAttribute('aria-busy', 'false');
                request = null;
            }
        }
    }

    form.elements.search.addEventListener('input', () => {
        invalidate();
        results.setAttribute('aria-busy', 'true');
        timer = setTimeout(() => load(filterUrl()), 350);
    });
    form.addEventListener('change', event => {
        if (event.target === form.elements.status || event.target === form.elements.sort) load(filterUrl());
    });
    form.addEventListener('submit', event => {
        if (!submit.hidden) return;
        event.preventDefault();
        load(filterUrl());
    });
    document.addEventListener('click', event => {
        const link = event.target.closest('a[data-order-reset], .order-pagination a');
        if (!link || (!form.contains(link) && !results.contains(link)) || event.defaultPrevented ||
            event.button !== 0 || event.ctrlKey || event.metaKey || event.shiftKey || event.altKey) return;
        event.preventDefault();
        const url = new URL(link.href);
        if (link.hasAttribute('data-order-reset')) {
            syncFields(url);
            load(url);
        } else if (results.getAttribute('aria-busy') !== 'true') {
            load(url, 'push');
        }
    });
    window.addEventListener('popstate', () => {
        const url = new URL(location.href);
        syncFields(url);
        load(url, 'none');
    });
})();
