const results = document.querySelector('#pizza-results');
const status = document.querySelector('#menu-status');

if (results && status) {

    let loading = false;

    results.addEventListener('click', async (event) => {

        const link = event.target.closest('[data-load-more]');

        if (!link || event.ctrlKey || event.metaKey ||
            event.shiftKey || event.altKey) {
            return;
        }

        event.preventDefault();

        if (loading) {
            return;
        }

        loading = true;

        link.setAttribute('aria-disabled', 'true');
        status.textContent = 'Načítavame ďalšie pizze…';

        try {

            const response = await fetch(link.dataset.fragmentUrl, {
                credentials: 'same-origin'
            });

            if (!response.ok) {
                throw new Error('HTTP ' + response.status);
            }

            const documentFragment = new DOMParser()
                .parseFromString(await response.text(), 'text/html');

            const batch = documentFragment.querySelector('.pizza-batch');

            if (!batch) {
                throw new Error('Missing pizza fragment');
            }

            results.append(document.importNode(batch, true));

            link.parentElement.remove();

            status.textContent = 'Ďalšie pizze boli načítané.';

        } catch (error) {

            status.textContent =
                'Ponuku sa nepodarilo načítať. Skúste znova.';

        } finally {

            loading = false;
            link.removeAttribute('aria-disabled');
        }
    });
}