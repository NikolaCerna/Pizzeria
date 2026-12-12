(() => {
    const form = document.getElementById('chef-order-filters');
    let results = document.getElementById('chef-order-results');
    const submit = document.getElementById('chef-filter-submit');
    const error = document.getElementById('chef-filter-error');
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
        form.elements.sort.value = url.searchParams.get('sort') || form.dataset.defaultSort;
        if (!form.elements.sort.value) form.elements.sort.value = form.dataset.defaultSort;
        window.refreshPizzeriaSelects?.(form);
    }

    function interacting() {
        return document.hidden || document.querySelector('dialog[open]') ||
            form.contains(document.activeElement) || results.contains(document.activeElement) ||
            document.getElementById('chef-active')?.contains(document.activeElement);
    }

    async function load(url, mode = 'replace') {
        const current = invalidate();
        const controller = new AbortController();
        request = controller;
        const fragmentUrl = new URL(url);
        fragmentUrl.searchParams.set('fragment', 'true');
        results.setAttribute('aria-busy', 'true');
        if (mode !== 'poll') error.hidden = true;
        try {
            const response = await fetch(fragmentUrl, {
                credentials: 'same-origin', cache: 'no-store', signal: controller.signal
            });
            if (!response.ok || new URL(response.url).pathname !== fragmentUrl.pathname) {
                throw new Error('Unexpected response');
            }
            const page = new DOMParser().parseFromString(await response.text(), 'text/html');
            const replacement = page.getElementById('chef-order-results');
            if (!replacement) throw new Error('Missing order results');
            if (current !== revision || document.querySelector('dialog[open]') ||
                (mode === 'poll' && interacting())) return;

            const active = document.getElementById('chef-active');
            const activeReplacement = page.getElementById('chef-active');
            if (active && activeReplacement && active.innerHTML !== activeReplacement.innerHTML &&
                !active.contains(document.activeElement)) {
                active.replaceWith(document.importNode(activeReplacement, true));
            }
            if (results.innerHTML !== replacement.innerHTML) {
                const next = document.importNode(replacement, true);
                results.replaceWith(next);
                results = next;
            }
            const canonical = new URL(response.url);
            canonical.searchParams.delete('fragment');
            if (mode === 'push') history.pushState(history.state, '', canonical);
            else if (canonical.href !== location.href) history.replaceState(history.state, '', canonical);
            if (mode === 'push') results.scrollIntoView({ block: 'start' });
            submit.hidden = true;
        } catch (exception) {
            if (current !== revision || exception.name === 'AbortError' || mode === 'poll') return;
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
        if (event.target === form.elements.sort) load(filterUrl());
    });
    form.addEventListener('submit', event => {
        if (!submit.hidden) return;
        event.preventDefault();
        load(filterUrl());
    });
    document.addEventListener('click', event => {
        const link = event.target.closest('a[data-chef-reset], a[data-chef-page]');
        if (!link || (!form.contains(link) && !results.contains(link)) || event.defaultPrevented ||
            event.button !== 0 || event.ctrlKey || event.metaKey || event.shiftKey || event.altKey) return;
        event.preventDefault();
        const url = new URL(link.href);
        if (link.hasAttribute('data-chef-reset')) {
            syncFields(url);
            load(url);
        } else if (results.getAttribute('aria-busy') !== 'true') {
            load(url, 'push');
        }
    });
    function poll() {
        if (!request && results.getAttribute('aria-busy') !== 'true' && !interacting()) {
            load(new URL(location.href), 'poll');
        }
    }
    setInterval(poll, 15000);
    document.addEventListener('visibilitychange', poll);
    window.addEventListener('pageshow', poll);
    window.addEventListener('popstate', () => {
        const url = new URL(location.href);
        syncFields(url);
        load(url, 'none');
    });
})();
