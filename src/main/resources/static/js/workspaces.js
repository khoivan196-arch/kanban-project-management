let currentUser = null;
let csrf = null;

let workspaces = [];
let activeWorkspaceId = null;
let deletedMode = false;

let workspaceModal;
let memberModal;
let settingsModal;

const $ = id => document.getElementById(id);

// Khởi tạo trang

document.addEventListener("DOMContentLoaded", async () => {

    try {

        workspaceModal = new bootstrap.Modal($("workspaceModal"));

        memberModal = new bootstrap.Modal($("memberModal"));

        settingsModal = new bootstrap.Modal($("settingsModal"));

        bindEvents();

        await loadCurrentUser();

        applyPermissions();

        await loadCsrf();

		if (isClient()) {

		    window.location.replace("/kanban.html");

		    return;

		} else {

		    await loadWorkspaces();

		}

    } catch (error) {

        showMessage(error.message, "danger");

    }

});

// Kiểm tra ADMIN

function isAdmin() {

    return String(currentUser?.systemRole ?? "")
        .trim()
        .toUpperCase() === "ADMIN";

}

// Kiểm tra CLIENT

function isClient() {

    return !isAdmin() &&
        String(currentUser?.jobPosition ?? "")
            .trim()
            .toUpperCase() === "CLIENT";

}

// Kiểm tra nhân viên

function isEmployee() {

    return currentUser !== null &&
        !isAdmin() &&
        !isClient();

}

// Kiểm tra quyền truy cập Workspace trên giao diện

function canAccessWorkspace() {

    return currentUser !== null && !isClient();

}

// Xử lý ký tự HTML

function escapeHtml(value) {

    return String(value ?? "")
        .replaceAll("&", "&amp;")
        .replaceAll("<", "&lt;")
        .replaceAll(">", "&gt;")
        .replaceAll('"', "&quot;")
        .replaceAll("'", "&#39;");

}

// Gọi API Backend

async function api(url, method = "GET", body = null) {

    const headers = {

        "Accept": "application/json"

    };

    if (body !== null) {

        headers["Content-Type"] = "application/json";

    }

    if (method !== "GET" && csrf) {

        headers[csrf.headerName] = csrf.token;

    }

    const response = await fetch(url, {

        method: method,

        headers: headers,

        credentials: "same-origin",

        cache: "no-store",

        body: body !== null
            ? JSON.stringify(body)
            : undefined

    });

    if (
        response.status === 401 ||
        (
            response.redirected &&
            response.url.includes("/login.html")
        )
    ) {

        window.location.href = "/login.html";

        throw new Error("Phiên đăng nhập đã hết hạn");

    }

    if (!response.ok) {

        const error = await response.json()
            .catch(() => ({}));

        const messages = {

            400: "Dữ liệu không hợp lệ",

            403: "Bạn không có quyền thực hiện",

            404: "Không tìm thấy dữ liệu",

            409: "Dữ liệu bị trùng hoặc vi phạm ràng buộc",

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

// Lấy thông tin tài khoản đang đăng nhập

async function loadCurrentUser() {

    currentUser = await api("/api/auth/me");

    $("currentUserName").textContent =
        currentUser.fullName || currentUser.username;

    $("sidebarName").textContent =
        currentUser.fullName || currentUser.username;

    $("sidebarRole").textContent =
        isClient() ? "CLIENT" : currentUser.systemRole;

    $("sidebarPosition").textContent =
        isAdmin() || isClient()
            ? ""
            : currentUser.jobPosition || "";

    $("roleCount").textContent =
        currentUser.systemRole;

}

// Lấy CSRF Token

async function loadCsrf() {

    csrf = await api("/api/auth/csrf");

    $("logoutCsrf").name =
        csrf.parameterName;

    $("logoutCsrf").value =
        csrf.token;

    $("logoutButton").disabled = false;

}

// Phân quyền giao diện

function applyPermissions() {

    const admin = isAdmin();

    const client = isClient();

    const employee = isEmployee();

    // Các chức năng dành riêng cho ADMIN

    document.querySelectorAll(".admin-only")
        .forEach(element => {

            element.classList.toggle("d-none", !admin);

        });

    // Workspaces: ADMIN và nhân viên

    $("workspacesMenu").classList.toggle(
        "d-none",
        client
    );

    // Projects: ADMIN và nhân viên

    $("projectsMenu").classList.toggle(
        "d-none",
        client
    );

    // My Tasks: Chỉ dành cho nhân viên

    $("myTasksButton").classList.toggle(
        "d-none",
        !employee
    );

    // Kanban Board: Tất cả tài khoản

    $("kanbanButton").classList.remove("d-none");

    // Dashboard: Tất cả tài khoản

    $("dashboardButton").classList.remove("d-none");

    // Ẩn nội dung Workspace đối với CLIENT

    $("workspacePanel").classList.toggle(
        "d-none",
        client
    );

    // Hiển thị giao diện chỉ xem cho CLIENT

    $("clientPanel").classList.toggle(
        "d-none",
        !client
    );

}

// Hiển thị giao diện dành cho CLIENT

function showClientPage(page) {

    if (!isClient()) return;

    if (page !== "Kanban Board" && page !== "Dashboard") {

        return;

    }

    $("workspacePanel").classList.add("d-none");

    $("clientPanel").classList.remove("d-none");

    $("message").classList.add("d-none");

    $("clientTitle").textContent = page;

    $("clientFeatureTitle").textContent = page;

    $("clientMessage").textContent =
        "Chức năng " + page + " đang được phát triển.";

    document.querySelectorAll(".nav-link")
        .forEach(element => {

            element.classList.remove("active");

        });

    if (page === "Kanban Board") {

        $("kanbanButton").classList.add("active");

        $("clientIcon").className =
            "bi bi-kanban fs-1 text-primary";

    } else {

        $("dashboardButton").classList.add("active");

        $("clientIcon").className =
            "bi bi-bar-chart fs-1 text-primary";

    }

    document.title = page + " | KanbanFlow";

}

// Mở Settings

function openSettings() {

    if (!isAdmin()) {

        showMessage(
            "Bạn không có quyền truy cập cài đặt hệ thống",
            "danger"
        );

        return;

    }

    settingsModal.show();

}

// Đăng ký sự kiện

function bindEvents() {

    $("settingsButton").addEventListener(
        "click",
        openSettings
    );

    document.querySelectorAll("[data-future]")
        .forEach(button => {

            button.addEventListener("click", () => {

                const feature = button.dataset.future;

                if (isClient()) {

                    showClientPage(feature);

                    return;

                }

                if (feature === "My Tasks" && !isEmployee()) {

                    return;

                }

                showMessage(

                    feature + " đang được phát triển.",

                    "info"

                );

            });

        });

    $("availableUsers").addEventListener(
        "change",
        () => {

            $("addMemberButton").disabled =
                !$("availableUsers").value;

        }
    );

    $("createButton").addEventListener(
        "click",
        openCreateModal
    );

    $("workspaceForm").addEventListener(
        "submit",
        saveWorkspace
    );

    $("activeButton").addEventListener(
        "click",
        async () => {

            if (!canAccessWorkspace()) return;

            deletedMode = false;

            $("searchInput").value = "";

            await loadWorkspaces();

        }
    );

    $("deletedButton").addEventListener(
        "click",
        async () => {

            if (!isAdmin()) return;

            deletedMode = true;

            $("searchInput").value = "";

            await loadWorkspaces();

        }
    );

    $("searchInput").addEventListener(
        "input",
        renderWorkspaces
    );

    $("addMemberButton").addEventListener(
        "click",
        addMember
    );

    $("workspaceList").addEventListener(
        "click",
        event => {

            if (!canAccessWorkspace()) return;

            const button =
                event.target.closest("[data-action]");

            if (!button) return;

            const id = button.dataset.id;

            switch (button.dataset.action) {

                case "edit":

                    openEditModal(id);

                    break;

                case "delete":

                    deleteWorkspace(id);

                    break;

                case "restore":

                    restoreWorkspace(id);

                    break;

                case "members":

                    openMembers(id);

                    break;

            }

        }
    );

    $("memberList").addEventListener(
        "click",
        event => {

            if (!isAdmin()) return;

            const button =
                event.target.closest("[data-remove]");

            if (button) {

                removeMember(button.dataset.remove);

            }

        }
    );

}

// Hiển thị thông báo

function showMessage(message, type = "success") {

    const element = $("message");

    element.className = `alert alert-${type}`;

    element.textContent = message;

}

// Hiển thị thông báo thành viên

function showMemberMessage(message, type = "success") {

    const element = $("memberMessage");

    element.className = `alert alert-${type}`;

    element.textContent = message;

}

// Định dạng ngày tháng

function formatDate(value) {

    if (!value) return "-";

    const date = new Date(value);

    return Number.isNaN(date.getTime())

        ? "-"

        : date.toLocaleDateString("vi-VN");

}

// Lấy danh sách Workspace

async function loadWorkspaces() {

    if (!canAccessWorkspace()) return;

    try {

        const activeWorkspaces =
            await api("/api/workspaces");

        $("workspaceCount").textContent =
            activeWorkspaces.length;

        $("memberCount").textContent =
            activeWorkspaces.reduce(

                (total, workspace) =>

                    total +
                    Number(workspace.memberCount || 0),

                0

            );

        workspaces = deletedMode

            ? await api("/api/workspaces/deleted")

            : activeWorkspaces;

        $("activeButton").className = deletedMode

            ? "btn btn-outline-primary"

            : "btn btn-primary";

        $("deletedButton").className =

            (deletedMode

                ? "btn btn-secondary"

                : "btn btn-outline-secondary")

            + (isAdmin() ? "" : " d-none");

        renderWorkspaces();

    } catch (error) {

        showMessage(error.message, "danger");

    }

}

// Hiển thị danh sách Workspace

function renderWorkspaces() {

    if (!canAccessWorkspace()) return;

    const keyword = $("searchInput").value
        .trim()
        .toLowerCase();

    const filtered = workspaces.filter(workspace =>

        String(workspace.name ?? "")
            .toLowerCase()
            .includes(keyword)

    );

    if (filtered.length === 0) {

        $("workspaceList").innerHTML = `

            <div class="col-12">

                <div class="card border-0 shadow-sm">

                    <div class="card-body text-center py-5">

                        <i class="bi bi-inbox fs-1 text-secondary"></i>

                        <h5 class="mt-3">
                            Không có Workspace
                        </h5>

                        <p class="text-secondary">
                            Không tìm thấy dữ liệu phù hợp
                        </p>

                    </div>

                </div>

            </div>

        `;

        return;

    }

    $("workspaceList").innerHTML = filtered.map(workspace => {

        const id = escapeHtml(workspace.workspaceId);

        let actions = "";

        if (deletedMode && isAdmin()) {

            actions = `

                <button class="btn btn-outline-success btn-sm"
                        data-action="restore"
                        data-id="${id}">

                    <i class="bi bi-arrow-counterclockwise"></i>
                    Khôi phục

                </button>

            `;

        } else {

            actions = `

                <button class="btn btn-outline-primary btn-sm"
                        data-action="members"
                        data-id="${id}">

                    <i class="bi bi-people"></i>
                    Thành viên

                </button>

            `;

            if (isAdmin()) {

                actions += `

                    <button class="btn btn-outline-secondary btn-sm"
                            data-action="edit"
                            data-id="${id}">

                        <i class="bi bi-pencil"></i>
                        Sửa

                    </button>

                    <button class="btn btn-outline-danger btn-sm"
                            data-action="delete"
                            data-id="${id}">

                        <i class="bi bi-trash"></i>
                        Xóa

                    </button>

                `;

            }

        }

        return `

            <div class="col-md-6 col-xl-4">

                <div class="card h-100 border-0 shadow-sm">

                    <div class="card-body">

                        <div class="d-flex justify-content-between
                                    align-items-center mb-3">

                            <div class="bg-primary-subtle
                                        text-primary rounded p-3">

                                <i class="bi bi-grid fs-3"></i>

                            </div>

                            <span class="badge
                                ${workspace.active

                                    ? "text-bg-success"

                                    : "text-bg-secondary"}">

                                ${workspace.active

                                    ? "Hoạt động"

                                    : "Đã xóa"}

                            </span>

                        </div>

                        <h5 class="fw-bold text-break">

                            ${escapeHtml(workspace.name)}

                        </h5>

                        <p class="text-secondary text-break">

                            ${escapeHtml(

                                workspace.description ||
                                "Chưa có mô tả"

                            )}

                        </p>

                        <hr>

                        <div class="small text-secondary mb-2">

                            <i class="bi bi-people me-2"></i>

                            ${escapeHtml(workspace.memberCount)}

                            thành viên

                        </div>

                        <div class="small text-secondary">

                            <i class="bi bi-calendar me-2"></i>

                            Ngày tạo:

                            ${formatDate(workspace.createdAt)}

                        </div>

                        ${deletedMode ? `

                            <div class="small text-danger mt-2">

                                Ngày xóa:

                                ${formatDate(workspace.deletedAt)}

                            </div>

                        ` : ""}

                    </div>

                    <div class="card-footer bg-white border-0
                                d-flex flex-wrap gap-2 pb-3">

                        ${actions}

                    </div>

                </div>

            </div>

        `;

    }).join("");

}

// Mở cửa sổ tạo Workspace

function openCreateModal() {

    if (!isAdmin()) return;

    $("workspaceForm").reset();

    $("workspaceId").value = "";

    $("modalTitle").textContent =
        "Tạo Workspace";

    $("formMessage").classList.add("d-none");

    workspaceModal.show();

}

// Mở cửa sổ chỉnh sửa Workspace

function openEditModal(id) {

    if (!isAdmin()) return;

    const workspace = workspaces.find(

        item => String(item.workspaceId) === String(id)

    );

    if (!workspace) return;

    $("workspaceId").value =
        workspace.workspaceId;

    $("workspaceName").value =
        workspace.name;

    $("workspaceDescription").value =
        workspace.description || "";

    $("modalTitle").textContent =
        "Chỉnh sửa Workspace";

    $("formMessage").classList.add("d-none");

    workspaceModal.show();

}

// Tạo hoặc cập nhật Workspace

async function saveWorkspace(event) {

    event.preventDefault();

    if (!isAdmin()) return;

    const id = $("workspaceId").value;

    const data = {

        name: $("workspaceName").value.trim(),

        description: $("workspaceDescription").value.trim()

    };

    if (!data.name) {

        $("formMessage").textContent =
            "Tên Workspace không được để trống";

        $("formMessage").classList.remove("d-none");

        return;

    }

    const button = event.submitter;

    if (button) button.disabled = true;

    try {

        if (id) {

            await api(

                `/api/workspaces/${id}`,

                "PUT",

                data

            );

        } else {

            await api(

                "/api/workspaces",

                "POST",

                data

            );

        }

        workspaceModal.hide();

        deletedMode = false;

        showMessage(

            id

                ? "Cập nhật Workspace thành công"

                : "Tạo Workspace thành công"

        );

        await loadWorkspaces();

    } catch (error) {

        $("formMessage").textContent =
            error.message;

        $("formMessage").classList.remove("d-none");

    } finally {

        if (button) button.disabled = false;

    }

}

// Xóa mềm Workspace

async function deleteWorkspace(id) {

    if (!isAdmin()) return;

    if (!confirm(

        "Bạn có muốn chuyển Workspace vào thùng rác?"

    )) {

        return;

    }

    try {

        await api(

            `/api/workspaces/${id}`,

            "DELETE"

        );

        showMessage(
            "Đã chuyển Workspace vào thùng rác"
        );

        await loadWorkspaces();

    } catch (error) {

        showMessage(error.message, "danger");

    }

}

// Khôi phục Workspace

async function restoreWorkspace(id) {

    if (!isAdmin()) return;

    try {

        await api(

            `/api/workspaces/${id}/restore`,

            "PATCH"

        );

        showMessage(
            "Khôi phục Workspace thành công"
        );

        await loadWorkspaces();

    } catch (error) {

        showMessage(error.message, "danger");

    }

}

// Mở cửa sổ quản lý thành viên

async function openMembers(id) {

    if (!canAccessWorkspace()) return;

    activeWorkspaceId = id;

    const workspace = workspaces.find(

        item => String(item.workspaceId) === String(id)

    );

    $("memberWorkspaceName").textContent =
        workspace?.name || "";

    $("memberMessage").classList.add("d-none");

    $("memberList").innerHTML = `

        <tr>

            <td colspan="6"
                class="text-center py-4">

                <div class="spinner-border spinner-border-sm
                            text-primary me-2"></div>

                Đang tải thành viên...

            </td>

        </tr>

    `;

    $("availableUsers").disabled = true;

    $("addMemberButton").disabled = true;

    $("availableUsers").innerHTML =

        '<option value="">Chọn người dùng</option>';

    memberModal.show();

    await loadMembers();

}

// Lấy danh sách thành viên

async function loadMembers() {

    if (!canAccessWorkspace()) return;

    const workspaceId = activeWorkspaceId;

    $("availableUsers").disabled = true;

    $("addMemberButton").disabled = true;

    try {

        const members = await api(

            `/api/workspaces/${workspaceId}/members`

        );

        if (workspaceId !== activeWorkspaceId) return;

        $("memberList").innerHTML = members.length === 0

            ? `

                <tr>

                    <td colspan="6"
                        class="text-center text-secondary py-4">

                        Workspace chưa có thành viên

                    </td>

                </tr>

            `

            : members.map(member => `

                <tr>

                    <td>

                        <i class="bi bi-person-circle
                                  text-primary me-2"></i>

                        ${escapeHtml(member.fullName)}

                    </td>

                    <td>

                        ${escapeHtml(member.email)}

                    </td>

                    <td>

                        <span class="badge text-bg-light">

                            ${escapeHtml(member.jobPosition)}

                        </span>

                    </td>

                    <td>

                        ${formatDate(member.joinedAt)}

                    </td>

                    <td>

                        <span class="badge

                            ${member.active

                                ? "text-bg-success"

                                : "text-bg-secondary"}">

                            ${member.active

                                ? "Hoạt động"

                                : "Vô hiệu hóa"}

                        </span>

                    </td>

                    <td>

                        ${isAdmin() ? `

                            <button class="btn btn-outline-danger btn-sm"

                                    data-remove="${escapeHtml(member.userId)}">

                                <i class="bi bi-person-dash"></i>

                                Xóa

                            </button>

                        ` : "-"}

                    </td>

                </tr>

            `).join("");

    } catch (error) {

        if (workspaceId !== activeWorkspaceId) return;

        $("memberList").innerHTML = `

            <tr>

                <td colspan="6"
                    class="text-center text-danger py-4">

                    Không tải được danh sách thành viên

                </td>

            </tr>

        `;

        showMemberMessage(error.message, "danger");

    }

    if (isAdmin() && workspaceId === activeWorkspaceId) {

        try {

            await loadAvailableUsers();

        } catch (error) {

            if (workspaceId !== activeWorkspaceId) return;

            $("availableUsers").innerHTML =

                '<option value="">Không tải được người dùng</option>';

            showMemberMessage(error.message, "danger");

        }

    }

}

// Lấy người dùng có thể thêm vào Workspace

async function loadAvailableUsers() {

    if (!isAdmin()) return;

    const workspaceId = activeWorkspaceId;

    const users = await api(

        `/api/workspaces/${workspaceId}/members/available`

    );

    if (workspaceId !== activeWorkspaceId) return;

    $("availableUsers").innerHTML =

        (users.length

            ? '<option value="">Chọn người dùng</option>'

            : '<option value="">Không còn người dùng phù hợp</option>')

        +

        users.map(user => `

            <option value="${escapeHtml(user.userId)}">

                ${escapeHtml(user.fullName)}

                - ${escapeHtml(user.jobPosition)}

                (${escapeHtml(user.email)})

            </option>

        `).join("");

    $("availableUsers").disabled =
        users.length === 0;

    $("addMemberButton").disabled = true;

}

// Thêm thành viên

async function addMember() {

    if (!isAdmin()) return;

    const workspaceId = activeWorkspaceId;

    const userId = $("availableUsers").value;

    if (!userId) {

        showMemberMessage(

            "Vui lòng chọn người dùng",

            "warning"

        );

        return;

    }

    $("addMemberButton").disabled = true;

    try {

        await api(

            `/api/workspaces/${workspaceId}/members/${userId}`,

            "POST"

        );

        if (workspaceId === activeWorkspaceId) {

            showMemberMessage(
                "Thêm thành viên thành công"
            );

            await loadMembers();

        }

        await loadWorkspaces();

    } catch (error) {

        if (workspaceId === activeWorkspaceId) {

            showMemberMessage(error.message, "danger");

            $("addMemberButton").disabled =
                !$("availableUsers").value;

        }

    }

}

// Xóa thành viên

async function removeMember(userId) {

    if (!isAdmin()) return;

    const workspaceId = activeWorkspaceId;

    if (!confirm(

        "Bạn có muốn xóa thành viên khỏi Workspace?"

    )) {

        return;

    }

    try {

        await api(

            `/api/workspaces/${workspaceId}/members/${userId}`,

            "DELETE"

        );

        if (workspaceId === activeWorkspaceId) {

            showMemberMessage(
                "Xóa thành viên thành công"
            );

            await loadMembers();

        }

        await loadWorkspaces();

    } catch (error) {

        if (workspaceId === activeWorkspaceId) {

            showMemberMessage(error.message, "danger");

        }

    }

}