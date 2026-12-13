document.addEventListener("click", function (event) {
    const toggle = event.target.closest("[data-toggle-password]");
    if (toggle) {
        const input = document.getElementById(toggle.dataset.togglePassword);
        if (input) {
            const show = input.type === "password";
            input.type = show ? "text" : "password";
            toggle.innerHTML = show ? '<i class="bi bi-eye-slash"></i>' : '<i class="bi bi-eye"></i>';
            toggle.setAttribute("aria-label", show ? "Ẩn mật khẩu" : "Hiện mật khẩu");
        }
    }

    const confirmButton = event.target.closest("[data-confirm]");
    if (confirmButton && !window.confirm(confirmButton.dataset.confirm)) {
        event.preventDefault();
    }
});

document.addEventListener("change", function (event) {
    if (event.target.id !== "image") return;
    const file = event.target.files && event.target.files[0];
    if (!file) return;
    const preview = document.getElementById("image-preview") || document.createElement("img");
    preview.id = "image-preview";
    preview.className = "form-preview";
    preview.alt = "Ảnh xem trước";
    preview.src = URL.createObjectURL(file);
    event.target.insertAdjacentElement("afterend", preview);
});
