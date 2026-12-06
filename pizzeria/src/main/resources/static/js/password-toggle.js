document.querySelectorAll("[data-password-target]").forEach((button) => {
    const input = document.getElementById(button.dataset.passwordTarget);
    const openEye = button.querySelector(".eye-open");
    const closedEye = button.querySelector(".eye-closed");

    if (!input || input.type !== "password" || !openEye || !closedEye) {
        return;
    }

    button.removeAttribute("hidden");
    openEye.style.display = "block";
    closedEye.style.display = "none";

    button.addEventListener("click", () => {
        const showPassword = input.type === "password";
        input.type = showPassword ? "text" : "password";

        openEye.style.display = showPassword ? "none" : "block";
        closedEye.style.display = showPassword ? "block" : "none";

        const label = showPassword ? "Skryť heslo" : "Zobraziť heslo";
        button.setAttribute("aria-label", label);
        button.title = label;
    });
});