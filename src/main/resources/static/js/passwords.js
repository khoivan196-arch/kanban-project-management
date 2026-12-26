(() => {
    "use strict";
    document.addEventListener("DOMContentLoaded", async () => {
        const personalButton = document.getElementById("accountPasswordButton");
        const adminPage = document.getElementById("userList");
        if (!personalButton && !adminPage) return;

        const el = document.createElement("div");
        el.className = "modal fade";
        el.id = "passwordModal";
        el.tabIndex = -1;
        el.setAttribute("aria-labelledby", "passwordModalTitle");
        el.innerHTML = `
            <div class="modal-dialog modal-dialog-centered">
                <form class="modal-content" id="passwordChangeForm">
                    <div class="modal-header">
                        <h5 class="modal-title" id="passwordModalTitle">Đổi mật khẩu</h5>
                        <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Đóng"></button>
                    </div>
                    <div class="modal-body">
                        <p class="text-secondary small" id="passwordAccountName"></p>
                        <div class="mb-3" id="passwordCurrentGroup">
                            <label class="form-label" for="passwordCurrent">Mật khẩu hiện tại</label>
                            <input class="form-control" type="password" id="passwordCurrent" autocomplete="current-password">
                        </div>
                        <div class="mb-3">
                            <label class="form-label" for="passwordNew">Mật khẩu mới</label>
                            <input class="form-control" type="password" id="passwordNew" autocomplete="new-password" minlength="8" maxlength="72" required>
                            <div class="form-text">Ít nhất 8 ký tự, tối đa 72 byte UTF-8.</div>
                        </div>
                        <div class="mb-3">
                            <label class="form-label" for="passwordConfirm">Xác nhận mật khẩu mới</label>
                            <input class="form-control" type="password" id="passwordConfirm" autocomplete="new-password" required>
                        </div>
                        <div class="form-check mb-3">
                            <input type="checkbox" class="form-check-input" id="passwordShow">
                            <label class="form-check-label" for="passwordShow">Hiện mật khẩu đang nhập</label>
                        </div>
                        <div class="alert alert-info small d-none" id="passwordResetHelp">Xác minh đúng người dùng trước khi cấp mật khẩu mới. Gửi riêng và yêu cầu người dùng đổi lại sau khi đăng nhập.</div>
                        <div class="alert d-none mb-0" id="passwordMessage" role="alert"></div>
                    </div>
                    <div class="modal-footer">
                        <button type="button" class="btn btn-secondary" data-bs-dismiss="modal">Đóng</button>
                        <button type="submit" class="btn btn-primary" id="passwordSubmit">Lưu mật khẩu</button>
                    </div>
                </form>
            </div>`;
        document.body.appendChild(el);
        const $ = id => document.getElementById(id);
        const modal = new bootstrap.Modal(el);
        const form = $("passwordChangeForm");
        let targetId = null;
        let saving = false;

        function showMessage(text, success = false) {
            const message = $("passwordMessage");
            message.className = "alert mb-0 alert-" + (success ? "success" : "danger");
            message.textContent = text;
        }

        function resetForm() {
            form.reset();
            ["passwordCurrent", "passwordNew", "passwordConfirm"].forEach(id => $(id).type = "password");
            $("passwordMessage").className = "alert d-none mb-0";
            $("passwordMessage").textContent = "";
            $("passwordSubmit").disabled = false;
        }

        function open(id, name) {
            if (saving) return;
            resetForm();
            targetId = id;
            const reset = targetId !== null;
            $("passwordModalTitle").textContent = reset ? "Đặt lại mật khẩu" : "Đổi mật khẩu";
            $("passwordAccountName").textContent = reset ? "Tài khoản: " + name : "Cài đặt tài khoản cá nhân";
            $("passwordCurrentGroup").classList.toggle("d-none", reset);
            $("passwordCurrent").required = !reset;
            $("passwordResetHelp").classList.toggle("d-none", !reset);
            $("passwordSubmit").textContent = reset ? "Đặt lại mật khẩu" : "Đổi mật khẩu";
            modal.show();
        }

        if (adminPage) adminPage.addEventListener("click", event => {
            const button = event.target.closest("[data-reset-password-id]");
            if (button && !button.disabled)
                open(button.dataset.resetPasswordId, button.dataset.resetPasswordName);
        });

        if (personalButton) {
            try {
                const response = await fetch("/api/auth/me", { credentials: "same-origin", cache: "no-store" });
                if (response.ok && !response.redirected) {
                    const user = await response.json();
                    if (user.active && user.systemRole === "USER") {
                        personalButton.classList.remove("d-none");
                        personalButton.addEventListener("click", () => open(null, ""));
                    }
                }
            } catch (_) { /* Existing application remains usable. */ }
        }

        $("passwordShow").addEventListener("change", event => {
            ["passwordCurrent", "passwordNew", "passwordConfirm"].forEach(id =>
                $(id).type = event.target.checked ? "text" : "password");
        });
        el.addEventListener("hide.bs.modal", event => { if (saving) event.preventDefault(); });
        el.addEventListener("hidden.bs.modal", resetForm);

        form.addEventListener("submit", async event => {
            event.preventDefault();
            if (saving) return;
            const newPassword = $("passwordNew").value;
            const confirmPassword = $("passwordConfirm").value;
            if (newPassword.trim().length === 0 || newPassword.length < 8 ||
                new TextEncoder().encode(newPassword).length > 72) {
                showMessage("Mật khẩu cần ít nhất 8 ký tự và không quá 72 byte UTF-8.");
                return;
            }
            if (newPassword !== confirmPassword) {
                showMessage("Mật khẩu xác nhận không khớp.");
                return;
            }
            const reset = targetId !== null;
            const body = { newPassword, confirmPassword };
            if (!reset) body.currentPassword = $("passwordCurrent").value;
            saving = true;
            $("passwordSubmit").disabled = true;
            try {
                const csrfResponse = await fetch("/api/auth/csrf", { credentials: "same-origin", cache: "no-store" });
                if (!csrfResponse.ok || csrfResponse.redirected) throw new Error("Phiên đăng nhập đã hết hạn.");
                const csrf = await csrfResponse.json();
                const response = await fetch(reset
                    ? "/api/admin/users/" + encodeURIComponent(targetId) + "/password"
                    : "/api/auth/password", {
                    method: "PUT",
                    credentials: "same-origin",
                    cache: "no-store",
                    headers: { "Content-Type": "application/json", "Accept": "application/json", [csrf.headerName]: csrf.token },
                    body: JSON.stringify(body)
                });
                if (response.redirected || response.status === 401) {
                    window.location.assign("/login.html"); return;
                }
                if (!response.ok) {
                    const error = await response.json().catch(() => ({}));
                    const fallback = !reset && response.status === 400 ? "Mật khẩu hiện tại không đúng hoặc mật khẩu mới không hợp lệ." :
                        response.status === 403 ? "Bạn không có quyền thực hiện." :
                        response.status === 404 ? "Không tìm thấy tài khoản." : "Không thể lưu mật khẩu.";
                    throw new Error(error.message || fallback);
                }
                resetForm();
                if (reset) {
                    showMessage("Đặt lại mật khẩu thành công. Hãy cung cấp mật khẩu mới cho đúng người dùng qua kênh riêng.", true);
                    return;
                }
                window.alert("Đổi mật khẩu thành công. Vui lòng đăng nhập lại.");
                window.location.assign("/login.html");
            } catch (error) {
                showMessage(error.message || "Không thể lưu mật khẩu.");
            } finally {
                saving = false;
                $("passwordSubmit").disabled = false;
            }
        });
    });
})();
