document.addEventListener("DOMContentLoaded", () => {

    const rows = document.querySelectorAll(
        "[data-variant-row]"
    );

    rows.forEach(row => {

        const checkbox = row.querySelector(
            "[data-variant-active]"
        );

        const price = row.querySelector(
            "[data-variant-price]"
        );

        const weight = row.querySelector(
            "[data-variant-weight]"
        );

        if (!checkbox || !price || !weight) {
            return;
        }

        function updateRow() {

            const enabled =
                checkbox.checked && !checkbox.disabled;

            price.disabled = !enabled;
            weight.disabled = !enabled;

            price.required = enabled;
            weight.required = enabled;

            row.classList.toggle(
                "variant-inactive",
                !enabled
            );
        }

        checkbox.addEventListener(
            "change", updateRow
        );

        updateRow();
    });
});