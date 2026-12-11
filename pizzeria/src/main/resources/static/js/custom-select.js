// Progressive enhancement: the native select stays the only submitted form field.
(() => {
    const enhanced = new WeakMap();
    let nextId = 0;
    let openSelect = null;

    function enhance(select) {
        // Multiple selections and native list boxes keep their native behavior.
        if (select.multiple || select.size > 1 || select.hidden) {
            return;
        }
        if (enhanced.has(select)) {
            enhanced.get(select).sync();
            return;
        }

        const id = 'pizzeria-select-' + ++nextId;
        const wrapper = document.createElement('div');
        wrapper.className = 'custom-select';
        const trigger = document.createElement('button');
        trigger.type = 'button';
        trigger.className = 'custom-select-trigger';
        trigger.id = id;
        trigger.setAttribute('role', 'combobox');
        trigger.setAttribute('aria-haspopup', 'listbox');
        trigger.setAttribute('aria-expanded', 'false');
        trigger.setAttribute('aria-controls', id + '-options');
        const value = document.createElement('span');
        value.className = 'custom-select-value';
        value.id = id + '-value';
        trigger.append(value);
        const popup = document.createElement('div');
        popup.className = 'custom-select-options';
        popup.id = id + '-options';
        popup.setAttribute('role', 'listbox');
        popup.hidden = true;
        const error = document.createElement('p');
        error.className = 'field-error custom-select-error';
        error.id = id + '-error';
        error.setAttribute('role', 'alert');
        error.hidden = true;

        const labels = Array.from(select.labels || []);
        labels.forEach((label, index) => {
            if (!label.id) label.id = id + '-label-' + index;
        });
        const labelledBy = select.getAttribute('aria-labelledby') || labels.map(label => label.id).join(' ');
        if (labelledBy) {
            trigger.setAttribute('aria-labelledby', labelledBy + ' ' + value.id);
            popup.setAttribute('aria-labelledby', labelledBy);
        } else {
            trigger.setAttribute('aria-label', select.getAttribute('aria-label') || 'Výber');
            popup.setAttribute('aria-label', select.getAttribute('aria-label') || 'Možnosti');
        }
        const describedBy = select.getAttribute('aria-describedby');
        if (describedBy) trigger.setAttribute('aria-describedby', describedBy);

        select.before(wrapper);
        wrapper.append(select, trigger, popup, error);
        select.classList.add('custom-select-native');
        select.tabIndex = -1;
        select.setAttribute('aria-hidden', 'true');
        let active = -1;
        let rows = [];
        let typed = '';
        let typingTime = 0;

        function disabled(option) {
            return option.disabled || option.parentElement.disabled === true || option.hidden || option.parentElement.hidden;
        }
        function enabledIndices() {
            return Array.from(select.options).flatMap((option, i) => disabled(option) ? [] : [i]);
        }
        function highlight(index) {
            active = index;
            rows.forEach((row, i) => row.classList.toggle('is-active', i === index));
            if (index >= 0 && rows[index] && !popup.hidden) {
                trigger.setAttribute('aria-activedescendant', rows[index].id);
                rows[index].scrollIntoView({ block: 'nearest' });
            } else {
                trigger.removeAttribute('aria-activedescendant');
            }
        }
        function sync() {
            const option = select.selectedOptions[0];
            value.textContent = option ? option.label : 'Vyberte možnosť';
            trigger.disabled = select.matches(':disabled');
            trigger.setAttribute('aria-required', String(select.required));
            rows.forEach((row, i) => {
                row.setAttribute('aria-selected', String(i === select.selectedIndex));
            });
            if (select.validity.valid) {
                error.hidden = true;
                trigger.removeAttribute('aria-invalid');
                if (describedBy) trigger.setAttribute('aria-describedby', describedBy);
                else trigger.removeAttribute('aria-describedby');
            }
            if (trigger.disabled) close();
        }
        function render() {
            popup.replaceChildren();
            rows = Array.from(select.options).map((option, index) => {
                const row = document.createElement('div');
                row.className = 'custom-select-option';
                row.id = id + '-option-' + index;
                row.setAttribute('role', 'option');
                row.setAttribute('aria-disabled', String(disabled(option)));
                row.hidden = option.hidden || option.parentElement.hidden;
                row.textContent = option.label;
                row.addEventListener('pointermove', () => {
                    if (!disabled(option)) highlight(index);
                });
                row.addEventListener('click', () => choose(index));
                popup.append(row);
                return row;
            });
            sync();
        }
        function close() {
            popup.hidden = true;
            wrapper.classList.remove('is-open', 'opens-up');
            trigger.setAttribute('aria-expanded', 'false');
            trigger.removeAttribute('aria-activedescendant');
            if (openSelect === api) openSelect = null;
        }
        function open() {
            if (trigger.disabled) return;
            if (openSelect && openSelect !== api) openSelect.close();
            render();
            if (!enabledIndices().length) return;
            popup.hidden = false;
            wrapper.classList.add('is-open');
            const bounds = trigger.getBoundingClientRect();
            const below = window.innerHeight - bounds.bottom;
            const above = bounds.top;
            const upwards = below < Math.min(popup.scrollHeight + 12, 260) && above > below;
            wrapper.classList.toggle('opens-up', upwards);
            popup.style.maxHeight = Math.max(70, Math.min(280, (upwards ? above : below) - 12)) + 'px';
            trigger.setAttribute('aria-expanded', 'true');
            openSelect = api;
            const indices = enabledIndices();
            highlight(indices.includes(select.selectedIndex) ? select.selectedIndex : indices[0]);
        }
        function choose(index) {
            const option = select.options[index];
            if (!option || disabled(option) || trigger.disabled) return;
            const changed = select.selectedIndex !== index;
            select.selectedIndex = index;
            sync();
            close();
            trigger.focus({ preventScroll: true });
            if (changed) {
                select.dispatchEvent(new Event('input', { bubbles: true }));
                select.dispatchEvent(new Event('change', { bubbles: true }));
            }
        }
        const api = { sync, close, wrapper };
        enhanced.set(select, api);
        render();

        trigger.addEventListener('click', () => popup.hidden ? open() : close());
        trigger.addEventListener('keydown', event => {
            const indices = enabledIndices();
            if (!indices.length) return;
            if (event.key === 'Tab') {
                close();
                return;
            }
            if (event.key === 'Escape') {
                if (!popup.hidden) {
                    event.preventDefault();
                    event.stopPropagation();
                    close();
                }
                return;
            }
            if (event.key === 'Enter' || event.key === ' ') {
                event.preventDefault();
                if (popup.hidden) open();
                else choose(active);
                return;
            }
            if (['ArrowDown', 'ArrowUp', 'Home', 'End'].includes(event.key)) {
                event.preventDefault();
                if (popup.hidden) open();
                const position = indices.indexOf(active);
                if (event.key === 'Home') highlight(indices[0]);
                else if (event.key === 'End') highlight(indices[indices.length - 1]);
                else highlight(indices[Math.max(0, Math.min(indices.length - 1,
                    position + (event.key === 'ArrowDown' ? 1 : -1)))]);
                return;
            }
            if (event.key.length === 1 && !event.ctrlKey && !event.metaKey && !event.altKey) {
                event.preventDefault();
                if (popup.hidden) open();
                const now = Date.now();
                typed = now - typingTime > 650 ? event.key : typed + event.key;
                typingTime = now;
                const match = indices.find(i => select.options[i].label.toLocaleLowerCase('sk')
                    .startsWith(typed.toLocaleLowerCase('sk')));
                if (match !== undefined) highlight(match);
            }
        });
        select.addEventListener('change', sync);
        select.addEventListener('input', sync);
        select.addEventListener('focus', () => trigger.focus());
        select.addEventListener('invalid', event => {
            event.preventDefault();
            error.textContent = select.validity.valueMissing ? 'Vyberte možnosť.' : 'Skontrolujte vybranú hodnotu.';
            error.hidden = false;
            trigger.setAttribute('aria-invalid', 'true');
            trigger.setAttribute('aria-describedby', [describedBy, error.id].filter(Boolean).join(' '));
            if (select.form?.querySelector(':invalid') === select) trigger.focus();
        });
        select.form?.addEventListener('reset', () => setTimeout(sync, 0));
        new MutationObserver(render).observe(select, { childList: true, subtree: true, attributes: true,
            attributeFilter: ['disabled', 'selected', 'label', 'hidden', 'required'], characterData: true });
    }

    window.refreshPizzeriaSelects = (root = document) => {
        root.querySelectorAll('select').forEach(enhance);
    };
    document.addEventListener('pointerdown', event => {
        if (openSelect && !openSelect.wrapper.contains(event.target)) openSelect.close();
    });
    document.addEventListener('focusin', event => {
        if (openSelect && !openSelect.wrapper.contains(event.target)) openSelect.close();
    });
    window.addEventListener('resize', () => openSelect?.close());
    window.addEventListener('pageshow', () => window.refreshPizzeriaSelects());
    document.addEventListener('DOMContentLoaded', () => {
        window.refreshPizzeriaSelects();
        // Also enhance selects inserted by future AJAX fragments.
        new MutationObserver(records => {
            for (const record of records) {
                for (const node of record.addedNodes) {
                    if (!(node instanceof Element)) continue;
                    if (node.matches('select')) enhance(node);
                    else if (node.querySelector('select')) window.refreshPizzeriaSelects(node);
                }
            }
        }).observe(document.body, { childList: true, subtree: true });
    });
})();
