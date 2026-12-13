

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

    document.addEventListener("DOMContentLoaded", () => {

        const input = document.getElementById("pizza-image");
        const preview = document.getElementById("pizza-image-preview");
        const error = document.getElementById("pizza-image-error");

        if (!input || !preview || !error) {
            return;
        }

        const originalImage = preview.src;

        const allowedTypes = [
            "image/jpeg",
            "image/png",
            "image/webp"
        ];

        const MAX_SIZE = 5 * 1024 * 1024;

        let previewUrl = null;

        function resetPreview() {

            if (previewUrl) {
                URL.revokeObjectURL(previewUrl);
                previewUrl = null;
            }

            preview.src = originalImage;
        }

        function showError(message) {

            error.textContent = message;
            error.hidden = false;

            input.value = "";

            resetPreview();
        }

        input.addEventListener("change", () => {

            error.hidden = true;

            resetPreview();

            const file = input.files[0];

            if (!file) {
                return;
            }

            if (file.type && !allowedTypes.includes(file.type)) {

                showError(
                    "Povolené formáty sú JPG, PNG a WebP."
                );

                return;
            }

            if (file.size > MAX_SIZE) {

                showError(
                    "Obrázok môže mať najviac 5 MB."
                );

                return;
            }

            previewUrl = URL.createObjectURL(file);

            preview.src = previewUrl;
        });

        preview.addEventListener("error", () => {

            if (previewUrl) {
                showError("Obrázok sa nepodarilo načítať.");
            }
        });

        window.addEventListener("pagehide", event => {

            if (!event.persisted && previewUrl) {
                URL.revokeObjectURL(previewUrl);
            }
        });
});