let currentUser = null;
let csrf = null;
let users = [];

let userModal = null;
let busy = false;

const $ = id => document.getElementById(id);

const POSITION_NAMES = {

    ADMIN: "Administrator",

    PM: "Project Manager",

    DEV: "Developer",

    TESTER: "Tester",

    QA: "Quality Assurance",

    QC: "Quality Control",

    BA: "Business Analyst",

    UI_UX: "UI/UX Designer",

    DEVOPS: "DevOps",

    DBA: "Database Administrator",

    CLIENT: "Client"

};

const POSITION_COLORS = {

    ADMIN: "danger",

    PM: "primary",

    DEV: "info",

    TESTER: "warning",

    QA: "success",

    QC: "success",

    BA: "secondary",

    UI_UX: "info",

    DEVOPS: "dark",

    DBA: "dark",

    CLIENT: "secondary"

};

document.addEventListener("DOMContentLoaded", async () => {

    try {

        userModal = new bootstrap.Modal(
            $("userModal")
        );

        currentUser = await api("/api/auth/me");

        if (currentUser.systemRole !== "ADMIN") {

            window.location.replace("/kanban.html");

            return;

        }

        $("currentUserName").textContent =
            currentUser.fullName || currentUser.username;

        $("sidebarName").textContent =
            currentUser.fullName || currentUser.username;

        await loadCsrf();

        bindEvents();

        await loadUsers();

    } catch (error) {

        showMessage(error.message, "danger");

    }

});

function escapeHtml(value) {

    return String(value ?? "")
        .replaceAll("&", "&amp;")
        .replaceAll("<", "&lt;")
        .replaceAll(">", "&gt;")
        .replaceAll('"', "&quot;")
        .replaceAll("'", "&#39;");

}

async function api(url, method = "GET", body = null) {

    const headers = {

        "Accept": "application/json"

    };

    if (body !== null) {

        headers["Content-Type"] = "application/json";

    }

    if (method !== "GET") {

        if (!csrf) {

            throw new Error(
                "Không tìm thấy mã xác thực CSRF"
            );

        }

        headers[csrf.headerName] = csrf.token;

    }

    const response = await fetch(url, {

        method,

        headers,

        credentials: "same-origin",

        cache: "no-store",

        body: body === null
            ? undefined
            : JSON.stringify(body)

    });

    if (

        response.status === 401 ||

        (

            response.redirected &&

            response.url.includes("/login.html")

        )

    ) {

        window.location.href = "/login.html";

        throw new Error(
            "Phiên đăng nhập đã hết hạn"
        );

    }

    if (!response.ok) {

        const error = await response.json()
            .catch(() => ({}));

        const messages = {

            400: "Dữ liệu không hợp lệ",

            403: "Bạn không có quyền thực hiện",

            404: "Không tìm thấy tài khoản",

            409: "Dữ liệu vi phạm ràng buộc hệ thống",

            500: "Lỗi hệ thống"

        };

        throw new Error(

            error.message ||

            messages[response.status] ||

            "Không thể thực hiện yêu cầu"

        );

    }

    if (response.status === 204) {

        return null;

    }

    return response.json();

}

async function loadCsrf() {

    csrf = await api("/api/auth/csrf");

    $("logoutCsrf").name =
        csrf.parameterName;

    $("logoutCsrf").value =
        csrf.token;

    $("logoutButton").disabled = false;

}

function showMessage(message, type = "success") {

    $("message").className =
        `alert alert-${type}`;

    $("message").textContent = message;

}

function showFormMessage(message) {

    $("formMessage").textContent = message;

    $("formMessage").classList.remove("d-none");

}

function formatDate(value) {

    if (!value) return "";

    const date = new Date(value);

    if (Number.isNaN(date.getTime())) {

        return "";

    }

    return date.toLocaleDateString("vi-VN");

}

function normalizeText(value) {

    return String(value ?? "")

        .toLowerCase()

        .normalize("NFD")

        .replace(/[\u0300-\u036f]/g, "")

        .replace(/đ/g, "d")

        .trim();

}

async function loadUsers() {

    users = await api("/api/admin/users");

    updateStatistics();

    renderUsers();

}

function updateStatistics() {

    $("totalUsers").textContent =
        users.length;

    $("activeUsers").textContent =
        users.filter(user =>
            user.active === true
        ).length;

    $("inactiveUsers").textContent =
        users.filter(user =>
            user.active !== true
        ).length;

    $("clientUsers").textContent =
        users.filter(user =>
            user.jobPosition === "CLIENT"
        ).length;

}

function getFilteredUsers() {

    const keyword = normalizeText(
        $("searchInput").value
    );

    const position =
        $("positionFilter").value;

    const status =
        $("statusFilter").value;

    return users.filter(user => {

        const matchesKeyword =

            !keyword ||

            normalizeText(user.fullName)
                .includes(keyword) ||

            normalizeText(user.username)
                .includes(keyword) ||

            normalizeText(user.email)
                .includes(keyword);

        const matchesPosition =

            !position ||

            user.jobPosition === position;

        const matchesStatus =

            !status ||

            String(user.active === true) === status;

        return matchesKeyword
            && matchesPosition
            && matchesStatus;

    });

}

function renderUsers() {

    const filteredUsers = getFilteredUsers();

    $("resultCount").textContent =
        `${filteredUsers.length} thành viên`;

    if (!filteredUsers.length) {

        $("userList").innerHTML = `

            <tr>

                <td colspan="8"
                    class="text-center text-secondary py-5">

                    <i class="bi bi-people display-6"></i>

                    <div class="mt-3">

                        Không tìm thấy thành viên

                    </div>

                </td>

            </tr>

        `;

        return;

    }

    $("userList").innerHTML =
        filteredUsers.map((user, index) => {

            const admin =
                user.systemRole === "ADMIN";

            const active =
                user.active === true;

            const positionName =

                POSITION_NAMES[user.jobPosition] ||

                user.jobPosition ||

                "Chưa xác định";

            const positionColor =

                POSITION_COLORS[user.jobPosition] ||

                "secondary";

            return `

                <tr>

                    <td class="ps-3">

                        ${index + 1}

                    </td>

                    <td>

                        <div class="d-flex align-items-center gap-2">

                            <i class="bi bi-person-circle
                                      fs-3 text-primary"></i>

                            <div>

                                <div class="fw-semibold">

                                    ${escapeHtml(user.fullName)}

                                </div>

                                <small class="text-secondary">

                                    @${escapeHtml(user.username)}

                                </small>

                            </div>

                        </div>

                    </td>

                    <td>

                        ${escapeHtml(user.email)}

                    </td>

                    <td>

                        <span class="badge text-bg-${admin
                            ? "danger"
                            : "secondary"}">

                            ${escapeHtml(user.systemRole)}

                        </span>

                    </td>

                    <td>

                        <span class="badge text-bg-${positionColor}">

                            ${escapeHtml(positionName)}

                        </span>

                    </td>

                    <td>

                        ${active ? `

                            <span class="badge text-bg-success">

                                <i class="bi bi-check-circle me-1"></i>

                                Hoạt động

                            </span>

                        ` : `

                            <span class="badge text-bg-danger">

                                <i class="bi bi-lock me-1"></i>

                                Không hoạt động

                            </span>

                        `}

                    </td>

                    <td>

                        ${formatDate(user.createdAt)}

                    </td>

                    <td class="text-center">

                        ${admin ? `

                            <span class="text-secondary small">

                                <i class="bi bi-shield-check me-1"></i>

                                Được bảo vệ

                            </span>

                        ` : `

                            <div class="d-flex flex-wrap
                                        justify-content-center gap-2">

                                <button type="button"

                                        class="btn btn-outline-primary btn-sm"

                                        data-action="edit"

                                        data-id="${escapeHtml(user.userId)}"

                                        title="Chỉnh sửa thành viên">

                                    <i class="bi bi-pencil"></i>

                                </button>

                                <button type="button" class="btn btn-outline-warning btn-sm"
                                        data-reset-password-id="${escapeHtml(user.userId)}"
                                        data-reset-password-name="${escapeHtml(user.username)}"
                                        title="Đặt lại mật khẩu" aria-label="Đặt lại mật khẩu">
                                    <i class="bi bi-key"></i>
                                </button>

                                ${active ? `

                                    <button type="button"

                                            class="btn btn-outline-danger btn-sm"

                                            data-action="deactivate"

                                            data-id="${escapeHtml(user.userId)}">

                                        <i class="bi bi-lock me-1"></i>

                                        Khóa

                                    </button>

                                ` : `

                                    <button type="button"

                                            class="btn btn-outline-success btn-sm"

                                            data-action="activate"

                                            data-id="${escapeHtml(user.userId)}">

                                        <i class="bi bi-unlock me-1"></i>

                                        Kích hoạt

                                    </button>

                                `}

                            </div>

                        `}

                    </td>

                </tr>

            `;

        }).join("");

}

function findUser(id) {

    return users.find(user =>

        String(user.userId) === String(id)

    );

}

function setBusy(value) {

    busy = value;

    $("saveButton").disabled = value;

    $("refreshButton").disabled = value;

    document.querySelectorAll(
        "#userList button"
    ).forEach(button => {

        button.disabled = value;

    });

}

function openEditModal(id) {

    if (busy) return;

    const user = findUser(id);

    if (!user) {

        showMessage(
            "Không tìm thấy tài khoản",
            "danger"
        );

        return;

    }

    if (user.systemRole === "ADMIN") {

        showMessage(
            "Không được thay đổi tài khoản ADMIN",
            "warning"
        );

        return;

    }

    $("userForm").reset();

    $("userId").value =
        user.userId;

    $("editUsername").value =
        user.username;

    $("editEmail").value =
        user.email;

    $("editFullName").value =
        user.fullName;

    const positionSelect = $("editJobPosition");

    Array.from(positionSelect.options)
        .forEach(option => {

            if (user.jobPosition === "CLIENT") {

                option.disabled =
                    option.value !== "CLIENT";

            } else {

                option.disabled =
                    option.value === "CLIENT";

            }

        });

    positionSelect.value =
        user.jobPosition;

    $("formMessage").classList.add("d-none");

    userModal.show();

}

async function saveUser(event) {

    event.preventDefault();

    if (busy) return;

    const id = $("userId").value;

    const user = findUser(id);

    if (!user || user.systemRole === "ADMIN") {

        return;

    }

    const data = {

        fullName:
            $("editFullName").value.trim(),

        jobPosition:
            $("editJobPosition").value

    };

    if (!data.fullName) {

        showFormMessage(
            "Họ tên không được để trống"
        );

        return;

    }

    if (!data.jobPosition) {

        showFormMessage(
            "Vui lòng chọn vị trí công việc"
        );

        return;

    }

    setBusy(true);

    $("formMessage").classList.add("d-none");

    try {

        const updated = await api(

            `/api/admin/users/${encodeURIComponent(id)}`,

            "PUT",

            data

        );

		updateLocalUser(updated);

		setBusy(false);

		userModal.hide();

		showMessage(
		    "Cập nhật thành viên thành công"
		);

    } catch (error) {

        showFormMessage(error.message);

    } finally {

        setBusy(false);

    }

}

function updateLocalUser(updatedUser) {

    users = users.map(user =>

        String(user.userId) ===
        String(updatedUser.userId)

            ? updatedUser

            : user

    );

    updateStatistics();

    renderUsers();

}

async function changeUserStatus(id, activate) {

    if (busy) return;

    const user = findUser(id);

    if (!user) {

        showMessage(
            "Không tìm thấy tài khoản",
            "danger"
        );

        return;

    }

    if (user.systemRole === "ADMIN") {

        showMessage(
            "Không được khóa tài khoản ADMIN",
            "warning"
        );

        return;

    }

    const confirmed = confirm(

        activate

            ? `Bạn có muốn kích hoạt tài khoản ${user.fullName}?`

            : `Bạn có muốn khóa tài khoản ${user.fullName}?`

    );

    if (!confirmed) return;

    setBusy(true);

    try {

        const action =
            activate ? "activate" : "deactivate";

        const updated = await api(

            `/api/admin/users/${encodeURIComponent(id)}/${action}`,

            "PATCH"

        );

        updateLocalUser(updated);

        showMessage(

            activate

                ? "Kích hoạt tài khoản thành công"

                : "Khóa tài khoản thành công"

        );

    } catch (error) {

        showMessage(
            error.message,
            "danger"
        );

    } finally {

        setBusy(false);

    }

}

async function refreshUsers() {

    if (busy) return;

    setBusy(true);

    try {

        await loadUsers();

        showMessage(
            "Đã cập nhật danh sách thành viên"
        );

    } catch (error) {

        showMessage(
            error.message,
            "danger"
        );

    } finally {

        setBusy(false);

    }

}

function clearFilters() {

    $("searchInput").value = "";

    $("positionFilter").value = "";

    $("statusFilter").value = "";

    renderUsers();

}

function handleUserAction(event) {

    const button = event.target.closest(
        "[data-action]"
    );

    if (!button || busy) return;

    const id = button.dataset.id;

    const action = button.dataset.action;

    switch (action) {

        case "edit":

            openEditModal(id);

            break;

        case "activate":

            changeUserStatus(id, true);

            break;

        case "deactivate":

            changeUserStatus(id, false);

            break;

    }

}

function bindEvents() {

    $("searchInput").addEventListener(

        "input",

        renderUsers

    );

    $("positionFilter").addEventListener(

        "change",

        renderUsers

    );

    $("statusFilter").addEventListener(

        "change",

        renderUsers

    );

    $("clearFilterButton").addEventListener(

        "click",

        clearFilters

    );

    $("refreshButton").addEventListener(

        "click",

        refreshUsers

    );

    $("userList").addEventListener(

        "click",

        handleUserAction

    );

    $("userForm").addEventListener(

        "submit",

        saveUser

    );

    $("userModal").addEventListener(

        "hide.bs.modal",

        event => {

            if (busy) {

                event.preventDefault();

            }

        }

    );

    document.querySelectorAll("[data-future]")
        .forEach(button => {

            button.addEventListener("click", () => {

                showMessage(

                    button.dataset.future +
                    " đang được phát triển",

                    "info"

                );

            });

        });

}