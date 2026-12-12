(() => {
    // The explicit back link uses the actual previous catalog entry, when present.
    // Direct visits and new tabs retain the normal link to the menu.
    const back = document.querySelector('[data-menu-back]');
    if (back) {
        back.addEventListener('click', (event) => {
            if (!isPlainClick(event) || !document.referrer || history.length <= 1) {
                return;
            }
            const previous = new URL(document.referrer);
            const fallback = new URL(back.href);
            if (previous.origin === fallback.origin && previous.pathname === fallback.pathname) {
                event.preventDefault();
                history.back();
            }
        });
    }

    const form = document.querySelector('#menu-filters');
    const results = document.querySelector('#pizza-results');
    const status = document.querySelector('#menu-status');
    const submitWrap = document.querySelector('#menu-submit-wrap');
    const reset = document.querySelector('#menu-reset');

    if (!form || !results || !status || !submitWrap || !reset ||
        !window.fetch || !window.AbortController) {
        return;
    }

    const search = form.elements.search;
    const tag = form.elements.tagId;
    const sort = form.elements.sort;
    let debounceTimer;
    let activeRequest = null;
    let revision = 0;
    let busy = false;
    let stale = false;

    // With JavaScript the controls apply themselves. The GET form remains a fallback.
    submitWrap.hidden = true;

    function setBusy(value) {
        busy = value;
        results.setAttribute('aria-busy', String(value));
    }

    // Keep routine updates available to screen readers, but show only errors visually.
    function setStatus(message, visible = false) {
        status.classList.toggle('visually-hidden', !visible);
        status.textContent = message;
    }

    function invalidateRequest() {
        clearTimeout(debounceTimer);
        revision++;
        if (activeRequest) {
            activeRequest.abort();
            activeRequest = null;
        }
        return revision;
    }

    function filterUrls() {
        const params = new URLSearchParams(new FormData(form));
        params.set('page', '0');
        const fragmentUrl = new URL(form.dataset.fragmentUrl, window.location.href);
        fragmentUrl.search = params.toString();
        const pageUrl = new URL(form.action, window.location.href);
        pageUrl.search = params.toString();
        return { fragmentUrl, pageUrl };
    }

    async function fetchBatch(url, signal) {
        const response = await fetch(url, {
            credentials: 'same-origin',
            signal
        });
        if (!response.ok) {
            throw new Error('HTTP ' + response.status);
        }
        const parsed = new DOMParser().parseFromString(await response.text(), 'text/html');
        const batch = parsed.querySelector('.pizza-batch');
        if (!batch) {
            throw new Error('Missing pizza fragment');
        }
        return document.importNode(batch, true);
    }

    function initImages(batch) {
        if (typeof initializePizzaImageFallbacks === 'function') {
            initializePizzaImageFallbacks(batch);
        }
    }

    function batches() {
        return [...results.querySelectorAll('.pizza-batch')];
    }

    function rememberMenu(cardId = null, pageUrl = window.location.href) {
        const rendered = batches();
        if (!rendered.length) {
            return;
        }
        history.replaceState({
            ...history.state,
            pizzaMenu: {
                firstPage: Number(rendered[0].dataset.page),
                lastPage: Number(rendered[rendered.length - 1].dataset.page),
                cardId,
                scrollY: window.scrollY
            }
        }, '', pageUrl);
    }

    function scrollToSavedCard(saved) {
        const card = saved.cardId && document.getElementById(saved.cardId);
        if (card) {
            card.scrollIntoView({ block: 'center', behavior: 'instant' });
        } else if (Number.isFinite(saved.scrollY)) {
            window.scrollTo({ top: saved.scrollY, behavior: 'instant' });
        }
    }

    function appendBatch(link, batch) {
        const oldNavigation = link.closest('[data-menu-navigation]');
        const nextNavigation = batch.querySelector('[data-menu-navigation]');
        if (!oldNavigation || !nextNavigation) {
            throw new Error('Missing menu navigation');
        }
        const previousLink = oldNavigation.querySelector('[data-menu-previous]');
        nextNavigation.querySelector('[data-menu-previous]')?.remove();
        if (previousLink) {
            nextNavigation.prepend(previousLink);
        }
        const hasCards = !!batch.querySelector('.pizza-card');
        if (!hasCards) {
            batch.querySelector('.menu-empty')?.remove();
        }
        results.append(batch);
        oldNavigation.remove();
        initImages(batch);
        return hasCards;
    }

    async function restoreMenu() {
        const saved = history.state?.pizzaMenu;
        const rendered = batches();
        if (!saved || !rendered.length || saved.firstPage !== Number(rendered[0].dataset.page)
                || !Number.isInteger(saved.lastPage) || saved.lastPage < saved.firstPage) {
            return;
        }
        if (saved.lastPage <= Number(rendered[rendered.length - 1].dataset.page)) {
            if (saved.cardId) {
                requestAnimationFrame(() => scrollToSavedCard(saved));
            }
            return;
        }

        const currentRevision = invalidateRequest();
        const controller = new AbortController();
        activeRequest = controller;
        setBusy(true);
        try {
            // Replay only the pages that were previously loaded, using the same server filters.
            let currentPage = Number(rendered[rendered.length - 1].dataset.page);
            while (currentPage < saved.lastPage) {
                const link = results.querySelector('[data-load-more]');
                if (!link) {
                    break;
                }
                const batch = await fetchBatch(link.dataset.fragmentUrl, controller.signal);
                if (currentRevision !== revision) {
                    return;
                }
                const nextPage = Number(batch.dataset.page);
                if (nextPage !== currentPage + 1) {
                    throw new Error('Unexpected menu page');
                }
                const hasCards = appendBatch(link, batch);
                currentPage = nextPage;
                if (!hasCards) {
                    break;
                }
            }
            if (currentRevision === revision) {
                requestAnimationFrame(() => {
                    if (currentRevision === revision) {
                        scrollToSavedCard(saved);
                    }
                });
            }
        } catch (error) {
            if (currentRevision === revision && error.name !== 'AbortError') {
                setStatus('Predchádzajúcu pozíciu sa nepodarilo obnoviť. Ďalšie položky môžete načítať znova.', true);
            }
        } finally {
            if (currentRevision === revision) {
                activeRequest = null;
                setBusy(false);
            }
        }
    }

    function scheduleSearch(delay) {
        const currentRevision = invalidateRequest();
        stale = true;
        setBusy(true);
        setStatus('Vyhľadávame…');
        debounceTimer = setTimeout(() => refreshResults(currentRevision), delay);
    }

    async function refreshResults(currentRevision) {
        const controller = new AbortController();
        activeRequest = controller;
        const { fragmentUrl, pageUrl } = filterUrls();

        try {
            const batch = await fetchBatch(fragmentUrl, controller.signal);
            if (currentRevision !== revision) {
                return;
            }
            results.replaceChildren(batch);
            initImages(batch);
            stale = false;
            submitWrap.hidden = true;
            // Keep the address shareable without adding a history entry for each keystroke.
            // Do not jump the viewport to the anchor while the user is typing.
            rememberMenu(null, pageUrl);
            setStatus(batch.querySelector('.pizza-card')
                ? 'Ponuka bola aktualizovaná.' : 'Nenašli sa žiadne výsledky.');
        } catch (error) {
            if (currentRevision === revision && error.name !== 'AbortError') {
                // Do not append pages belonging to the previous filters after a failed search.
                submitWrap.hidden = false;
                setStatus('Ponuku sa nepodarilo načítať. Skúste znova.', true);
            }
        } finally {
            if (currentRevision === revision) {
                activeRequest = null;
                setBusy(false);
            }
        }
    }

    search.addEventListener('input', () => scheduleSearch(350));
    tag.addEventListener('change', () => scheduleSearch(0));
    sort.addEventListener('change', () => scheduleSearch(0));
    form.addEventListener('submit', (event) => {
        event.preventDefault();
        scheduleSearch(0);
    });

    function isPlainClick(event) {
        return !event.ctrlKey && !event.metaKey && !event.shiftKey && !event.altKey &&
            event.button === 0;
    }

    reset.addEventListener('click', (event) => {
        if (!isPlainClick(event)) {
            return;
        }
        event.preventDefault();
        search.value = '';
        tag.value = '';
        sort.value = 'name-asc';
        window.refreshPizzeriaSelects?.(form);
        scheduleSearch(0);
    });

    results.addEventListener('click', async (event) => {
        if (!isPlainClick(event)) {
            return;
        }
        const suggestion = event.target.closest('[data-menu-suggestion]');
        if (suggestion) {
            event.preventDefault();
            search.value = suggestion.dataset.search;
            scheduleSearch(0);
            search.focus({ preventScroll: true });
            return;
        }

        const detail = event.target.closest('[data-menu-detail]');
        if (detail) {
            if (!stale) {
                rememberMenu(detail.closest('.pizza-card')?.id || null);
            }
            return;
        }

        const link = event.target.closest('[data-load-more]');
        if (!link) {
            return;
        }
        event.preventDefault();
        if (busy || stale) {
            return;
        }

        const currentRevision = invalidateRequest();
        const controller = new AbortController();
        activeRequest = controller;
        setBusy(true);
        link.setAttribute('aria-disabled', 'true');
        setStatus('Načítavame ďalšie položky…');

        try {
            const batch = await fetchBatch(link.dataset.fragmentUrl, controller.signal);
            if (currentRevision !== revision) {
                return;
            }
            const hasCards = appendBatch(link, batch);
            rememberMenu();
            setStatus(hasCards ? 'Ďalšie položky boli načítané.'
                : 'Ďalšie položky už nie sú dostupné.');
        } catch (error) {
            if (currentRevision === revision && error.name !== 'AbortError') {
                setStatus('Ponuku sa nepodarilo načítať. Skúste znova.', true);
            }
        } finally {
            if (currentRevision === revision) {
                activeRequest = null;
                setBusy(false);
                link.removeAttribute('aria-disabled');
            }
        }
    });

    restoreMenu();
    window.addEventListener('pageshow', (event) => {
        if (event.persisted && history.state?.pizzaMenu?.cardId) {
            scrollToSavedCard(history.state.pizzaMenu);
        }
    });
})();
