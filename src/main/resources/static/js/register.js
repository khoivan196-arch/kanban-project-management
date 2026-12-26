let csrf = null;

let busy = false;

const $ = id => document.getElementById(id);

document.addEventListener("DOMContentLoaded", async () => {

    bindEvents();

    try {

        await loadCsrf();

        $("registerButton").disabled = false;

    } catch (error) {

        showMessage(
            "Không thể kết nối đến hệ thống. Vui lòng tải lại trang.",
            "danger"
        );
    }
});

async function loadCsrf() {

    const response = await fetch("/api/auth/csrf", {

        method: "GET",

        credentials: "same-origin",

        cache: "no-store"

    });

    if (!response.ok) {

        throw new Error("Không thể lấy CSRF Token");
    }

    csrf = await response.json();

    if (!csrf.token || !csrf.headerName) {

        throw new Error("CSRF Token không hợp lệ");
    }
}

function showMessage(message, type = "danger") {

    const element = $("message");

    element.className = `alert alert-${type}`;

    element.textContent = message;
}

function hideMessage() {

    $("message").className = "alert d-none";

    $("message").textContent = "";
}

function setBusy(value) {

    busy = value;

    const button = $("registerButton");

    button.disabled = value || !csrf;

    if (value) {

        button.innerHTML = `
            <span class="spinner-border
                         spinner-border-sm me-2"></span>
            Đang tạo tài khoản...
        `;

    } else {

        button.innerHTML = `
            <i class="bi bi-person-plus me-2"></i>
            Đăng ký tài khoản
        `;
    }
}

function togglePassword(inputId, buttonId) {

    const input = $(inputId);

    const button = $(buttonId);

    const isPassword = input.type === "password";

    input.type = isPassword ? "text" : "password";

    button.innerHTML = isPassword
        ? '<i class="bi bi-eye-slash"></i>'
        : '<i class="bi bi-eye"></i>';
}

function validateForm(data) {

    if (!data.fullName) {

        return "Vui lòng nhập họ và tên";
    }

    if (!/^[a-zA-Z0-9_]{3,50}$/.test(data.username)) {

        return "Username phải từ 3 đến 50 ký tự, chỉ chứa chữ, số và dấu gạch dưới";
    }

    if (!/^[a-zA-Z0-9._%+-]+@gmail\.com$/.test(data.email)) {

        return "Vui lòng sử dụng địa chỉ Gmail hợp lệ";
    }

    if (!data.jobPosition) {

        return "Vui lòng chọn vị trí công việc";
    }

    if (data.password.length < 8) {

        return "Mật khẩu phải có ít nhất 8 ký tự";
    }

    if (new TextEncoder().encode(data.password).length > 72) {

        return "Mật khẩu vượt quá độ dài cho phép";
    }

    if (data.password !== data.confirmPassword) {

        return "Mật khẩu xác nhận không khớp";
    }

    return null;
}

async function register(event) {

    event.preventDefault();

    if (busy || !csrf) {

        return;
    }

    hideMessage();

    const data = {

        fullName: $("fullName").value.trim(),

        username: $("username").value.trim(),

        email: $("email").value.trim().toLowerCase(),

        jobPosition: $("jobPosition").value,

        password: $("password").value,

        confirmPassword: $("confirmPassword").value

    };

    const validationError = validateForm(data);

    if (validationError) {

        showMessage(validationError);

        return;
    }

    setBusy(true);

    let success = false;

    try {

        const response = await fetch("/api/admin/users/register", {

            method: "POST",

            credentials: "same-origin",

            headers: {

                "Content-Type": "application/json",

                [csrf.headerName]: csrf.token

            },

            body: JSON.stringify(data)

        });

        if (response.redirected) {
            throw new Error("Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập Admin lại.");
        }
        let result = {};

        try {

            result = await response.json();

        } catch (error) {

            result = {};
        }

        if (!response.ok) {

            let errorMessage;

            switch (response.status) {

                case 400:

                    errorMessage =
                        "Thông tin tài khoản không hợp lệ";

                    break;

                case 403:

                    errorMessage =
                        "Chỉ Admin được tạo tài khoản. Vui lòng kiểm tra phiên đăng nhập.";

                    break;

                case 409:

                    errorMessage =
                        "Username hoặc email đã được sử dụng";

                    break;

                case 500:

                    errorMessage =
                        "Lỗi hệ thống. Vui lòng thử lại sau";

                    break;

                default:

                    errorMessage =
                        "Tạo tài khoản không thành công";
            }

            throw new Error(
                result.message || errorMessage
            );
        }

        if (response.status !== 201) {

            throw new Error(
                "Phiên đăng nhập đã hết hạn hoặc phản hồi không hợp lệ"
            );
        }

        success = true;

        showMessage(

            result.message ||
            "Tạo tài khoản thành công. Hãy vào danh sách Users để kích hoạt.",

            "success"
        );

        $("registerForm").reset();

        $("registerButton").innerHTML = `
            <i class="bi bi-check-circle me-2"></i>
            Tạo tài khoản thành công
        `;

        $("registerForm")
            .querySelectorAll("input, select, button")
            .forEach(element => {

                element.disabled = true;

            });

    } catch (error) {

        showMessage(error.message);

    } finally {

        if (!success) {

            setBusy(false);
        }
    }
}

function bindEvents() {

    $("registerForm").addEventListener(
        "submit",
        register
    );

    $("togglePassword").addEventListener(
        "click",
        () => togglePassword(
            "password",
            "togglePassword"
        )
    );

    $("toggleConfirmPassword").addEventListener(
        "click",
        () => togglePassword(
            "confirmPassword",
            "toggleConfirmPassword"
        )
    );
}