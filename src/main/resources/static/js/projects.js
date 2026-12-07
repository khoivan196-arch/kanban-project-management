let currentUser = null;
let csrf = null;

let projects = [];
let workspaces = [];
let availableUsers = [];

let activeProject = null;
let deletedMode = false;

let projectModal;
let memberModal;

const $ = id => document.getElementById(id);

const STATUS = {

    PLANNING: {
        name: "Lập kế hoạch",
        color: "warning"
    },

    IN_PROGRESS: {
        name: "Đang thực hiện",
        color: "primary"
    },

    ON_HOLD: {
        name: "Tạm dừng",
        color: "secondary"
    },

    COMPLETED: {
        name: "Hoàn thành",
        color: "success"
    },

    CANCELLED: {
        name: "Đã hủy",
        color: "danger"
    }

};

document.addEventListener("DOMContentLoaded", async () => {

    try {

        projectModal = new bootstrap.Modal(
            $("projectModal")
        );

        memberModal = new bootstrap.Modal(
            $("memberModal")
        );

        currentUser = await api("/api/auth/me");

        if (isClient()) {

            window.location.replace("/workspaces.html");

            return;

        }

        applyPermissions();

        bindEvents();

        await loadCsrf();

        await loadWorkspaces();

        const workspaceId =
            new URLSearchParams(window.location.search)
                .get("workspaceId");

        if (workspaceId) {

            $("workspaceFilter").value = workspaceId;

        }

        await loadProjects();

    } catch (error) {

        $("projectPanel").classList.remove("d-none");

        showMessage(error.message, "danger");

    }

});

function isAdmin() {

    return String(currentUser?.systemRole ?? "")
        .toUpperCase() === "ADMIN";

}

function isClient() {

    return !isAdmin() &&
        String(currentUser?.jobPosition ?? "")
            .toUpperCase() === "CLIENT";

}

function canManage(project) {

    return isAdmin() ||
        project?.currentRole === "OWNER_PM";

}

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

    if (method !== "GET" && csrf) {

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

async function loadCsrf() {

    csrf = await api("/api/auth/csrf");

    $("logoutCsrf").name = csrf.parameterName;

    $("logoutCsrf").value = csrf.token;

    $("logoutButton").disabled = false;

}

function applyPermissions() {

    document.querySelectorAll(".admin-only")
        .forEach(element => {

            element.classList.toggle(
                "d-none",
                !isAdmin()
            );

        });

    $("myTasksButton").classList.toggle(
        "d-none",
        isAdmin()
    );

    $("currentUserName").textContent =
        currentUser.fullName || currentUser.username;

    $("sidebarName").textContent =
        currentUser.fullName || currentUser.username;

    $("sidebarRole").textContent = isAdmin()

        ? "ADMIN"

        : currentUser.jobPosition;

    $("projectPanel").classList.remove("d-none");

}

function showMessage(message, type = "success") {

    $("message").className = `alert alert-${type}`;

    $("message").textContent = message;

}

function showMemberMessage(message, type = "success") {

    $("memberMessage").className = `alert alert-${type}`;

    $("memberMessage").textContent = message;

}

function formatDate(value) {

    if (!value) return "Chưa xác định";

    const date = new Date(value);

    return Number.isNaN(date.getTime())

        ? "-"

        : date.toLocaleDateString("vi-VN");

}

async function loadWorkspaces() {

    workspaces = await api("/api/workspaces");

    const options = workspaces.map(workspace => `

        <option value="${escapeHtml(workspace.workspaceId)}">

            ${escapeHtml(workspace.name)}

        </option>

    `).join("");

    $("workspaceFilter").innerHTML =

        '<option value="">Tất cả Workspace</option>'

        + options;

    $("projectWorkspace").innerHTML =

        '<option value="">Chọn Workspace</option>'

        + options;

}

async function loadProjects() {

    try {

        const activeProjects = await api("/api/projects");

        $("totalCount").textContent =
            activeProjects.length;

        $("planningCount").textContent =
            activeProjects.filter(
                p => p.status === "PLANNING"
            ).length;

        $("progressCount").textContent =
            activeProjects.filter(
                p => p.status === "IN_PROGRESS"
            ).length;

        $("completedCount").textContent =
            activeProjects.filter(
                p => p.status === "COMPLETED"
            ).length;

        projects = deletedMode

            ? await api("/api/projects/deleted")

            : activeProjects;

        $("activeButton").className = deletedMode

            ? "btn btn-outline-primary"

            : "btn btn-primary";

        $("deletedButton").className =

            (deletedMode

                ? "btn btn-secondary"

                : "btn btn-outline-secondary")

            + (isAdmin() ? "" : " d-none");

        renderProjects();

    } catch (error) {

        showMessage(error.message, "danger");

    }

}

function renderProjects() {

    const keyword = $("searchInput").value
        .trim()
        .toLowerCase();

    const workspaceId = $("workspaceFilter").value;

    const status = $("statusFilter").value;

    const filtered = projects.filter(project => {

        const matchesKeyword =

            project.name.toLowerCase().includes(keyword)

            ||

            project.projectKey.toLowerCase().includes(keyword);

        const matchesWorkspace =

            !workspaceId

            ||

            String(project.workspaceId) === workspaceId;

        const matchesStatus =

            !status || project.status === status;

        return matchesKeyword &&
            matchesWorkspace &&
            matchesStatus;

    });

    if (filtered.length === 0) {

        $("projectList").innerHTML = `

            <div class="col-12">

                <div class="card border-0 shadow-sm">

                    <div class="card-body text-center py-5">

                        <i class="bi bi-folder-x fs-1 text-secondary"></i>

                        <h5 class="mt-3">

                            Không có dự án

                        </h5>

                        <p class="text-secondary">

                            Không tìm thấy dự án phù hợp

                        </p>

                    </div>

                </div>

            </div>

        `;

        return;

    }

    $("projectList").innerHTML = filtered.map(project => {

        const id = escapeHtml(project.projectId);

        const statusInfo = STATUS[project.status] || {

            name: project.status,

            color: "secondary"

        };

        let actions = "";

        if (deletedMode) {

            if (isAdmin()) {

                actions = `

                    <button class="btn btn-outline-success btn-sm"
                            data-action="restore"
                            data-id="${id}">

                        <i class="bi bi-arrow-counterclockwise"></i>

                        Khôi phục

                    </button>

                `;

            }

        } else {

            actions = `

                <button class="btn btn-outline-primary btn-sm"
                        data-action="kanban"
                        data-id="${id}">

                    <i class="bi bi-kanban"></i>

                    Kanban

                </button>

                <button class="btn btn-outline-primary btn-sm"
                        data-action="members"
                        data-id="${id}">

                    <i class="bi bi-people"></i>

                    Thành viên

                </button>

            `;

            if (canManage(project)) {

                actions += `

                    <button class="btn btn-outline-secondary btn-sm"
                            data-action="edit"
                            data-id="${id}">

                        <i class="bi bi-pencil"></i>

                        Sửa

                    </button>

                `;

            }

            if (isAdmin()) {

                actions += `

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

                                <i class="bi bi-folder fs-3"></i>

                            </div>

                            <span class="badge text-bg-${statusInfo.color}">

                                ${escapeHtml(statusInfo.name)}

                            </span>

                        </div>

                        <div class="small text-secondary mb-1">

                            ${escapeHtml(project.projectKey)}

                        </div>

                        <h5 class="fw-bold text-break">

                            ${escapeHtml(project.name)}

                        </h5>

                        <p class="small text-secondary">

                            <i class="bi bi-grid me-1"></i>

                            ${escapeHtml(project.workspaceName)}

                        </p>

                        <p class="text-secondary text-break">

                            ${escapeHtml(
                                project.description ||
                                "Chưa có mô tả"
                            )}

                        </p>

                        <hr>

                        <div class="small mb-2">

                            <i class="bi bi-person-badge me-2"></i>

                            PM:

                            <strong>

                                ${escapeHtml(
                                    project.ownerName ||
                                    "Chưa chỉ định"
                                )}

                            </strong>

                        </div>

                        <div class="small mb-2">

                            <i class="bi bi-person-check me-2"></i>

                            Team Lead:

                            <strong>

                                ${escapeHtml(
                                    project.teamLeadName ||
                                    "Chưa chỉ định"
                                )}

                            </strong>

                        </div>

                        <div class="small mb-2">

                            <i class="bi bi-people me-2"></i>

                            ${escapeHtml(project.memberCount)}

                            thành viên

                        </div>

                        <div class="small mb-2">

                            <i class="bi bi-calendar-event me-2"></i>

                            Bắt đầu:

                            ${formatDate(project.startDate)}

                        </div>

                        <div class="small mb-2">

                            <i class="bi bi-calendar-check me-2"></i>

                            Kết thúc:

                            ${formatDate(project.endDate)}

                        </div>

                        <span class="badge text-bg-light">

                            ${escapeHtml(project.currentRole)}

                        </span>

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

function findProject(id) {

    return projects.find(

        project => String(project.projectId) === String(id)

    );

}

function openCreateModal() {

    if (!isAdmin()) return;

    $("projectForm").reset();

    $("projectId").value = "";

    $("modalTitle").textContent = "Tạo dự án";

    $("projectWorkspace").disabled = false;

    $("projectKey").disabled = false;

    $("projectStatus").value = "PLANNING";

    $("projectStatus").disabled = true;

    $("projectWorkspace").value =
        $("workspaceFilter").value;

    $("formMessage").classList.add("d-none");

    projectModal.show();

}

function openEditModal(id) {

    const project = findProject(id);

    if (!project || !canManage(project)) return;

    $("projectForm").reset();

    $("modalTitle").textContent = "Chỉnh sửa dự án";

    $("projectId").value = project.projectId;

    $("projectWorkspace").value = project.workspaceId;

    $("projectKey").value = project.projectKey;

    $("projectName").value = project.name;

    $("projectDescription").value =
        project.description || "";

    $("startDate").value = project.startDate || "";

    $("endDate").value = project.endDate || "";

    $("projectStatus").value = project.status;

    $("projectWorkspace").disabled = true;

    $("projectKey").disabled = true;

    $("projectStatus").disabled = false;

    $("formMessage").classList.add("d-none");

    projectModal.show();

}

async function saveProject(event) {

    event.preventDefault();

    const id = $("projectId").value;

    if (!id && !isAdmin()) return;

    if (id && !canManage(findProject(id))) return;

    const data = {

        workspaceId: Number(
            $("projectWorkspace").value
        ),

        projectKey: $("projectKey").value
            .trim()
            .toUpperCase(),

        name: $("projectName").value.trim(),

        description: $("projectDescription").value.trim(),

        status: $("projectStatus").value,

        startDate: $("startDate").value || null,

        endDate: $("endDate").value || null

    };

    const button = event.submitter;

    if (button) button.disabled = true;

    try {

        if (!data.workspaceId || !data.name || !data.projectKey) {

            throw new Error(
                "Vui lòng nhập đầy đủ thông tin"
            );

        }

        if (
            data.startDate &&
            data.endDate &&
            data.endDate < data.startDate
        ) {

            throw new Error(
                "Ngày kết thúc không được trước ngày bắt đầu"
            );

        }

        await api(

            id ? `/api/projects/${id}` : "/api/projects",

            id ? "PUT" : "POST",

            data

        );

        projectModal.hide();

        deletedMode = false;

        showMessage(

            id

                ? "Cập nhật dự án thành công"

                : "Tạo dự án thành công"

        );

        await loadProjects();

    } catch (error) {

        $("formMessage").textContent = error.message;

        $("formMessage").classList.remove("d-none");

    } finally {

        if (button) button.disabled = false;

    }

}

async function deleteProject(id) {

    if (!isAdmin()) return;

    if (!confirm(
        "Bạn có muốn chuyển dự án vào thùng rác?"
    )) return;

    try {

        await api(`/api/projects/${id}`, "DELETE");

        showMessage("Đã chuyển dự án vào thùng rác");

        await loadProjects();

    } catch (error) {

        showMessage(error.message, "danger");

    }

}

async function restoreProject(id) {

    if (!isAdmin()) return;

    try {

        await api(

            `/api/projects/${id}/restore`,

            "PATCH"

        );

        showMessage("Khôi phục dự án thành công");

        await loadProjects();

    } catch (error) {

        showMessage(error.message, "danger");

    }

}

function getAllowedRoles(jobPosition) {

    if (jobPosition === "CLIENT") {

        return ["VIEWER"];

    }

    const roles = [

        "MEMBER",

        "TEAM_LEAD",

        "VIEWER"

    ];

    if (isAdmin() && jobPosition === "PM") {

        roles.unshift("OWNER_PM");

    }

    return roles;

}

function roleOptions(roles, selected = "") {

    return roles.map(role => `

        <option value="${escapeHtml(role)}"
                ${role === selected ? "selected" : ""}>

            ${escapeHtml(role)}

        </option>

    `).join("");

}

function updateAvailableRoles() {

    const user = availableUsers.find(

        item => String(item.userId) ===
            $("availableUsers").value

    );

    $("memberRole").innerHTML = user

        ? roleOptions(
            getAllowedRoles(user.jobPosition)
        )

        : "";

    $("addMemberButton").disabled = !user;

}

async function openMembers(id) {

    const project = findProject(id);

    if (!project) return;

    activeProject = project;

    $("memberProjectName").textContent =
        project.projectKey + " - " + project.name;

    $("memberMessage").classList.add("d-none");

    $("addMemberSection").classList.toggle(

        "d-none",

        !canManage(project)

    );

    $("memberList").innerHTML = `

        <tr>

            <td colspan="5" class="text-center py-4">

                Đang tải thành viên...

            </td>

        </tr>

    `;

    $("availableUsers").innerHTML =
        '<option value="">Chọn thành viên</option>';

    $("memberRole").innerHTML = "";

    $("addMemberButton").disabled = true;

    memberModal.show();

    await loadMembers();

}

async function loadMembers() {

    if (!activeProject) return;

    const project = activeProject;

    const id = project.projectId;

    try {

        const members = await api(

            `/api/projects/${id}/members`

        );

        if (activeProject?.projectId !== id) return;

        $("memberList").innerHTML = members.length

            ? members.map(member => {

                const manageable =

                    canManage(project)

                    &&

                    (
                        isAdmin() ||
                        member.projectRole !== "OWNER_PM"
                    );

                const roles = getAllowedRoles(
                    member.jobPosition
                );

                if (!roles.includes(member.projectRole)) {

                    roles.push(member.projectRole);

                }

                return `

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

                            ${escapeHtml(member.jobPosition)}

                        </td>

                        <td>

                            ${manageable ? `

                                <select class="form-select form-select-sm"
                                        data-role-user="${escapeHtml(member.userId)}"
                                        data-original-role="${escapeHtml(member.projectRole)}">

                                    ${roleOptions(
                                        roles,
                                        member.projectRole
                                    )}

                                </select>

                            ` : `

                                <span class="badge text-bg-primary">

                                    ${escapeHtml(member.projectRole)}

                                </span>

                            `}

                        </td>

                        <td>

                            ${manageable ? `

                                <button class="btn btn-outline-danger btn-sm"
                                        data-remove="${escapeHtml(member.userId)}">

                                    <i class="bi bi-person-dash"></i>

                                    Xóa

                                </button>

                            ` : "-"}

                        </td>

                    </tr>

                `;

            }).join("")

            : `

                <tr>

                    <td colspan="5"
                        class="text-center text-secondary py-4">

                        Dự án chưa có thành viên

                    </td>

                </tr>

            `;

        if (canManage(project)) {

            await loadAvailableUsers(id);

        }

    } catch (error) {

        if (activeProject?.projectId !== id) return;

        $("memberList").innerHTML = `

            <tr>

                <td colspan="5"
                    class="text-center text-danger">

                    Không tải được thành viên

                </td>

            </tr>

        `;

        showMemberMessage(error.message, "danger");

    }

}

async function loadAvailableUsers(id) {

    const users = await api(

        `/api/projects/${id}/members/available`

    );

    if (activeProject?.projectId !== id) return;

    availableUsers = users;

    $("availableUsers").innerHTML =

        '<option value="">Chọn thành viên</option>'

        +

        users.map(user => `

            <option value="${escapeHtml(user.userId)}">

                ${escapeHtml(user.fullName)}

                - ${escapeHtml(user.jobPosition)}

            </option>

        `).join("");

    updateAvailableRoles();

}

async function addMember() {

    if (!activeProject || !canManage(activeProject)) return;

    const id = activeProject.projectId;

    const userId = $("availableUsers").value;

    const role = $("memberRole").value;

    if (!userId || !role) {

        showMemberMessage(

            "Vui lòng chọn người dùng và vai trò",

            "warning"

        );

        return;

    }

    $("addMemberButton").disabled = true;

    try {

        await api(

            `/api/projects/${id}/members/${userId}`,

            "POST",

            {

                projectRole: role

            }

        );

        if (activeProject?.projectId === id) {

            showMemberMessage("Thêm thành viên thành công");

            await loadMembers();

        }

        await loadProjects();

    } catch (error) {

        if (activeProject?.projectId === id) {

            showMemberMessage(error.message, "danger");

            $("addMemberButton").disabled = false;

        }

    }

}

async function updateMemberRole(select) {

    if (!activeProject || !canManage(activeProject)) return;

    const id = activeProject.projectId;

    const userId = select.dataset.roleUser;

    const oldRole = select.dataset.originalRole;

    const newRole = select.value;

    if (!confirm(
        `Đổi vai trò từ ${oldRole} sang ${newRole}?`
    )) {

        select.value = oldRole;

        return;

    }

    select.disabled = true;

    try {

        await api(

            `/api/projects/${id}/members/${userId}/role`,

            "PATCH",

            {

                projectRole: newRole

            }

        );

        if (activeProject?.projectId === id) {

            showMemberMessage("Cập nhật vai trò thành công");

            await loadMembers();

        }

        await loadProjects();

    } catch (error) {

        select.value = oldRole;

        showMemberMessage(error.message, "danger");

    } finally {

        select.disabled = false;

    }

}

async function removeMember(userId) {

    if (!activeProject || !canManage(activeProject)) return;

    const id = activeProject.projectId;

    if (!confirm(
        "Bạn có muốn xóa thành viên khỏi dự án?"
    )) return;

    try {

        await api(

            `/api/projects/${id}/members/${userId}`,

            "DELETE"

        );

        if (activeProject?.projectId === id) {

            showMemberMessage("Xóa thành viên thành công");

            await loadMembers();

        }

        await loadProjects();

    } catch (error) {

        showMemberMessage(error.message, "danger");

    }

}

function bindEvents() {

    $("createButton").addEventListener(

        "click",

        openCreateModal

    );

    $("projectForm").addEventListener(

        "submit",

        saveProject

    );

    $("searchInput").addEventListener(

        "input",

        renderProjects

    );

    $("workspaceFilter").addEventListener(

        "change",

        renderProjects

    );

    $("statusFilter").addEventListener(

        "change",

        renderProjects

    );

    $("activeButton").addEventListener("click", async () => {

        deletedMode = false;

        await loadProjects();

    });

    $("deletedButton").addEventListener("click", async () => {

        if (!isAdmin()) return;

        deletedMode = true;

        await loadProjects();

    });

    $("availableUsers").addEventListener(

        "change",

        updateAvailableRoles

    );

    $("addMemberButton").addEventListener(

        "click",

        addMember

    );

    $("projectList").addEventListener("click", event => {

        const button = event.target.closest("[data-action]");

        if (!button) return;

        const id = button.dataset.id;

        switch (button.dataset.action) {

            case "edit":

                openEditModal(id);

                break;

            case "delete":

                deleteProject(id);

                break;

            case "restore":

                restoreProject(id);

                break;

            case "members":

                openMembers(id);

                break;

				case "kanban":

				    window.location.href =
				        `/kanban.html?projectId=${encodeURIComponent(id)}`;

				    break;

        }

    });

    $("memberList").addEventListener("click", event => {

        const button = event.target.closest("[data-remove]");

        if (button) {

            removeMember(button.dataset.remove);

        }

    });

    $("memberList").addEventListener("change", event => {

        if (event.target.matches("[data-role-user]")) {

            updateMemberRole(event.target);

        }

    });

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