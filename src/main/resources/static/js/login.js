document.addEventListener("DOMContentLoaded", async function () {

    const loginForm = document.getElementById("loginForm");

    const emailInput = document.getElementById("email");

    const passwordInput = document.getElementById("password");

    const csrfInput = document.getElementById("csrfToken");

    const loginButton = document.getElementById("loginButton");

    const togglePassword = document.getElementById("togglePassword");

    const passwordIcon = document.getElementById("passwordIcon");

    const message = document.getElementById("message");

    let csrfReady = false;

    function showMessage(content, type = "danger") {

        message.className = "alert alert-" + type;

        message.textContent = content;
    }

    function hideMessage() {

        message.className = "alert d-none";

        message.textContent = "";
    }

    const params = new URLSearchParams(window.location.search);

    if (params.has("error")) {

        showMessage(
            "Gmail hoặc mật khẩu không chính xác, "
            + "hoặc tài khoản chưa được kích hoạt."
        );

    } else if (params.has("logout")) {

        showMessage(
            "Đăng xuất thành công.",
            "success"
        );
    }

    togglePassword.addEventListener("click", function () {

        const isHidden = passwordInput.type === "password";

        passwordInput.type = isHidden ? "text" : "password";

        passwordIcon.className = isHidden
            ? "bi bi-eye-slash"
            : "bi bi-eye";

        togglePassword.setAttribute(
            "aria-label",
            isHidden ? "Ẩn mật khẩu" : "Hiện mật khẩu"
        );
    });

    loginForm.addEventListener("submit", function (event) {

        hideMessage();

        if (!csrfReady) {

            event.preventDefault();

            showMessage("Vui lòng tải lại trang.");

            return;
        }

        const email = emailInput.value.trim().toLowerCase();

        const password = passwordInput.value;

        const gmailPattern = /^[^\s@]+@gmail\.com$/i;

        if (!gmailPattern.test(email)) {

            event.preventDefault();

            showMessage("Vui lòng nhập Gmail hợp lệ.");

            emailInput.focus();

            return;
        }

        if (password.length === 0) {

            event.preventDefault();

            showMessage("Vui lòng nhập mật khẩu.");

            passwordInput.focus();

            return;
        }

        emailInput.value = email;

        loginButton.disabled = true;

        loginButton.innerHTML = `
            <span class="spinner-border spinner-border-sm me-2">
            </span>
            Đang đăng nhập...
        `;
    });

    try {

        const response = await fetch("/api/auth/csrf", {

            method: "GET",

            credentials: "same-origin",

            cache: "no-store",

            headers: {
                "Accept": "application/json"
            }
        });

        if (!response.ok) {
            throw new Error("Cannot get CSRF token");
        }

        const data = await response.json();

        if (!data.token || !data.parameterName) {
            throw new Error("Invalid CSRF token");
        }

        csrfInput.name = data.parameterName;

        csrfInput.value = data.token;

        csrfReady = true;

        loginButton.disabled = false;

    } catch (error) {

        console.error(error);

        showMessage(
            "Không thể kết nối máy chủ. Vui lòng tải lại trang."
        );

        loginButton.disabled = true;
    }
});