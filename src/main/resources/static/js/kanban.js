let currentUser = null;
let csrf = null;

let board = null;
let projectId = null;
let assignableUsers = [];

let sortables = [];
let issueModal;
let busy = false;
let loadVersion = 0;
let boardLoading = false;

let pendingIssueId = new URLSearchParams(
    window.location.search
).get("issueId");

const $ = id => document.getElementById(id);

const MANAGER_ROLES = [
    "ADMIN",
    "OWNER_PM",
    "TEAM_LEAD"
];

const COLUMN_COLORS = {
    TODO: "secondary",
    IN_PROGRESS: "primary",
    REVIEW: "warning",
    DONE: "success"
};

const PRIORITY_COLORS = {
    HIGHEST: "danger",
    HIGH: "danger",
    MEDIUM: "warning",
    LOW: "success",
    LOWEST: "secondary"
};

const TYPE_ICONS = {
    TASK: "check-square",
    BUG: "bug",
    STORY: "bookmark"
};

// =========================
// KHỞI TẠO
// =========================

document.addEventListener("DOMContentLoaded", async () => {

    try {

        issueModal = new bootstrap.Modal(
            $("issueModal")
        );

        currentUser = await api("/api/auth/me");

        applyPermissions();

        await loadCsrf();

        bindEvents();

        await loadProjects();

        connectRealtime();

    } catch (error) {

        showMessage(error.message, "danger");
    }
});

// =========================
// PHÂN QUYỀN
// =========================

function isAdmin() {

    return currentUser?.systemRole === "ADMIN";
}

function isClient() {

    return !isAdmin() &&
        String(currentUser?.jobPosition ?? "")
            .trim()
            .toUpperCase() === "CLIENT";
}

function currentRole() {

    return board?.currentRole || "VIEWER";
}

function canAssign() {

    return MANAGER_ROLES.includes(currentRole());
}

function canCreate() {

    return board !== null &&
        currentRole() !== "VIEWER";
}

function canConfigure() {

    return ["ADMIN", "OWNER_PM"]
        .includes(currentRole());
}

function canDelete() {

    return canConfigure();
}

function canEdit(issue) {

    if (!issue) return false;

    if (canAssign()) return true;

    return currentRole() === "MEMBER"
        && issue.assigneeId != null
        && String(issue.assigneeId) ===
            String(currentUser.userId);
}

// =========================
// KIỂM TRA TRẠNG THÁI
// =========================

function isBoardBusy() {

    return busy
        || labelsBusy
        || detailBusy
        || boardLoading
        || realtimeDragging;
}

function updateInteractionState() {

    const locked = isBoardBusy();

    $("projectSelect").disabled = locked;

    [
        "searchInput",
        "priorityFilter",
        "labelFilter",
        "assigneeFilter",
        "deadlineFilter",
        "clearFiltersButton",
        "createButton",
        "manageLabelsButton"

    ].forEach(id => {

        $(id).disabled = locked || !board;
    });
}

// =========================
// XỬ LÝ HTML
// =========================

function escapeHtml(value) {

    return String(value ?? "")
        .replaceAll("&", "&amp;")
        .replaceAll("<", "&lt;")
        .replaceAll(">", "&gt;")
        .replaceAll('"', "&quot;")
        .replaceAll("'", "&#39;");
}

// =========================
// REST API
// =========================

async function api(url, method = "GET", body = null) {

    let requestOptions = {};

    if (typeof method === "object" && method !== null) {

        requestOptions = method;

        method = requestOptions.method || "GET";

        body = requestOptions.body ?? null;
    }

    method = String(method).toUpperCase();

    const headers = {

        "Accept": "application/json",

        ...(requestOptions.headers || {})
    };

    let requestBody;

    if (body !== null) {

        if (body instanceof FormData) {

            requestBody = body;

        } else {

            headers["Content-Type"] = "application/json";

            requestBody = typeof body === "string"
                ? body
                : JSON.stringify(body);
        }
    }

    if (!["GET", "HEAD", "OPTIONS"].includes(method)
            && csrf) {

        headers[csrf.headerName] = csrf.token;
    }

    const response = await fetch(url, {

        ...requestOptions,

        method,

        headers,

        credentials: "same-origin",

        cache: "no-store",

        body: requestBody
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

            413: "Dung lượng tài liệu quá lớn",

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

// =========================
// CSRF
// =========================

async function loadCsrf() {

    csrf = await api("/api/auth/csrf");

    $("logoutCsrf").name = csrf.parameterName;

    $("logoutCsrf").value = csrf.token;

    $("logoutButton").disabled = false;
}

// =========================
// PHÂN QUYỀN GIAO DIỆN
// =========================

function applyPermissions() {

    $("currentUserName").textContent =
        currentUser.fullName || currentUser.username;

    $("sidebarName").textContent =
        currentUser.fullName || currentUser.username;

    $("sidebarRole").textContent =
        isAdmin() ? "ADMIN" : currentUser.jobPosition;

    document.querySelectorAll(".admin-only")
        .forEach(element => {

            element.classList.toggle(

                "d-none",

                !isAdmin()
            );
        });

    updateBoardPermissions();
}

function updateBoardPermissions() {

    const viewer = isClient() ||
        (board !== null && currentRole() === "VIEWER");

    document.querySelectorAll(".staff-only")
        .forEach(element => {

            element.classList.toggle(

                "d-none",

                viewer
            );
        });

    $("myTasksButton").classList.toggle(

        "d-none",

        isAdmin() || viewer
    );

    $("createButton").classList.toggle(

        "d-none",

        !canCreate()
    );

    $("manageLabelsButton").classList.toggle(

        "d-none",

        !board || !canManageLabels()
    );

    $("viewerMessage").classList.toggle(

        "d-none",

        !board || !viewer
    );

    $("sidebarRole").textContent = board

        ? currentRole()

        : isAdmin()

            ? "ADMIN"

            : currentUser.jobPosition;

    updateFilterPermissions();

    updateInteractionState();
}

// =========================
// THÔNG BÁO
// =========================

function showMessage(message, type = "success") {

    $("message").className =
        `alert alert-${type}`;

    $("message").textContent = message;
}

function formatDate(value) {

    if (!value) return "";

    const date = new Date(value);

    return Number.isNaN(date.getTime())

        ? ""

        : date.toLocaleDateString("vi-VN");
}

// =========================
// BỘ LỌC CÔNG VIỆC
// =========================

function normalizeSearchText(value) {

    return String(value ?? "")

        .normalize("NFD")

        .replace(/[\u0300-\u036f]/g, "")

        .replace(/đ/g, "d")

        .replace(/Đ/g, "D")

        .trim()

        .toLowerCase();
}

function localDateString(date) {

    const year = date.getFullYear();

    const month = String(
        date.getMonth() + 1
    ).padStart(2, "0");

    const day = String(
        date.getDate()
    ).padStart(2, "0");

    return `${year}-${month}-${day}`;
}

function getIssueStatusCategory(issue) {

    if (!board || !issue) return "";

    const column = board.columns.find(item =>

        String(item.columnId) ===
            String(issue.columnId)

        ||

        item.issues.some(task =>

            String(task.issueId) ===
                String(issue.issueId)
        )
    );

    return column?.statusCategory || "";
}

function updateFilterPermissions() {

    const disabled = !board || isBoardBusy();

    $("assigneeFilter").disabled = disabled;

    $("deadlineFilter").disabled = disabled;

    $("clearFiltersButton").disabled = disabled;
}

// =========================
// LỌC THEO THÀNH VIÊN
// =========================

function renderAssigneeFilter() {

    const selectedValue =
        $("assigneeFilter").value;

    const members = new Map();

    assignableUsers.forEach(user => {

        if (user.userId != null) {

            members.set(String(user.userId), {

                userId: user.userId,

                fullName: user.fullName ||
                    user.username ||
                    "Người dùng"
            });
        }
    });

    const issues = board?.columns
        .flatMap(column => column.issues) || [];

    issues.forEach(issue => {

        if (issue.assigneeId != null) {

            const id = String(issue.assigneeId);

            if (!members.has(id)) {

                members.set(id, {

                    userId: issue.assigneeId,

                    fullName: issue.assigneeName ||
                        "Người dùng " + id
                });
            }
        }
    });

    const users = Array.from(members.values())

        .sort((a, b) =>

            a.fullName.localeCompare(
                b.fullName,
                "vi"
            )
        );

    $("assigneeFilter").innerHTML = `

        <option value="">
            Tất cả thành viên
        </option>

        <option value="ME">
            Công việc của tôi
        </option>

        <option value="UNASSIGNED">
            Chưa phân công
        </option>

        ${users.map(user => `

            <option value="${escapeHtml(user.userId)}">

                ${escapeHtml(user.fullName)}

            </option>

        `).join("")}
    `;

    const exists = Array.from(
        $("assigneeFilter").options
    ).some(option =>

        option.value === selectedValue
    );

    $("assigneeFilter").value =
        exists ? selectedValue : "";
}

function matchesAssigneeFilter(issue) {

    const selected =
        $("assigneeFilter").value;

    if (!selected) return true;

    if (selected === "ME") {

        return issue.assigneeId != null

            && String(issue.assigneeId) ===
                String(currentUser.userId);
    }

    if (selected === "UNASSIGNED") {

        return issue.assigneeId == null;
    }

    return String(issue.assigneeId) === selected;
}

// =========================
// LỌC THEO DEADLINE
// =========================

function matchesDeadlineFilter(issue) {

    const selected =
        $("deadlineFilter").value;

    if (!selected) return true;

    const status =
        getIssueStatusCategory(issue);

    const completed = status === "DONE";

    const dueDate = issue.dueDate

        ? String(issue.dueDate).slice(0, 10)

        : "";

    const todayDate = new Date();

    const today = localDateString(todayDate);

    const nextDate = new Date(todayDate);

    nextDate.setDate(nextDate.getDate() + 7);

    const nextSevenDays =
        localDateString(nextDate);

    switch (selected) {

        case "OVERDUE":

            return !completed
                && Boolean(dueDate)
                && dueDate < today;

        case "TODAY":

            return !completed
                && dueDate === today;

        case "NEXT_7_DAYS":

            return !completed
                && Boolean(dueDate)
                && dueDate > today
                && dueDate <= nextSevenDays;

        case "NO_DEADLINE":

            return !dueDate;

        case "COMPLETED":

            return completed;

        default:

            return true;
    }
}

function isIssueOverdue(issue) {

    if (!issue.dueDate) return false;

    if (getIssueStatusCategory(issue) === "DONE") {

        return false;
    }

    const today = localDateString(new Date());

    return String(issue.dueDate)
        .slice(0, 10) < today;
}

// =========================
// XÓA BỘ LỌC
// =========================

function clearAllFilters() {

    $("searchInput").value = "";

    $("priorityFilter").value = "";

    $("labelFilter").value = "";

    $("assigneeFilter").value = "";

    $("deadlineFilter").value = "";
}

function hasFilter() {

    return Boolean(

        $("searchInput").value.trim() ||

        $("priorityFilter").value ||

        $("labelFilter").value ||

        $("assigneeFilter").value ||

        $("deadlineFilter").value
    );
}

function filterIssue(issue) {

    const keyword = normalizeSearchText(
        $("searchInput").value
    );

    const priority =
        $("priorityFilter").value;

    const matchesKeyword =

        !keyword ||

        normalizeSearchText(issue.title)
            .includes(keyword) ||

        normalizeSearchText(issue.issueKey)
            .includes(keyword);

    const matchesPriority =

        !priority ||

        issue.priority === priority;

    const matchesLabel =
        matchesLabelFilter(issue);

    const matchesAssignee =
        matchesAssigneeFilter(issue);

    const matchesDeadline =
        matchesDeadlineFilter(issue);

    return matchesKeyword

        && matchesPriority

        && matchesLabel

        && matchesAssignee

        && matchesDeadline;
}

// =========================
// TẢI DANH SÁCH DỰ ÁN
// =========================

async function loadProjects() {

    const projects = await api(
        "/api/kanban/projects"
    );

    $("projectSelect").innerHTML =

        '<option value="">Chọn dự án</option>'

        +

        projects.map(project => `

            <option value="${escapeHtml(project.projectId)}">

                ${escapeHtml(project.projectKey)}

                -

                ${escapeHtml(project.name)}

            </option>

        `).join("");

    if (!projects.length) {

        showMessage(

            "Bạn chưa được tham gia dự án nào",

            "info"
        );

        return;
    }

    const requestedId =

        new URLSearchParams(location.search)
            .get("projectId");

    const selected = projects.find(project =>

        String(project.projectId) === requestedId

    ) || projects[0];

    if (requestedId &&
            String(selected.projectId) !== requestedId) {

        pendingIssueId = null;
    }

    $("projectSelect").value =
        selected.projectId;

    await loadBoard(selected.projectId);
}

// =========================
// HỦY SORTABLE
// =========================

function destroySortables() {

    sortables.forEach(sortable => {

        sortable.destroy();
    });

    sortables = [];
}

// =========================
// TẢI KANBAN BOARD
// =========================

async function loadBoard(id) {

    const version = ++loadVersion;

    const previousProjectId = projectId;

    projectId = id ? String(id) : null;

    const projectChanged =
        previousProjectId !== projectId;

    const selectedLabel = projectChanged

        ? ""

        : $("labelFilter").value;

    const selectedAssignee = projectChanged

        ? ""

        : $("assigneeFilter").value;

    boardLoading = true;

    board = null;

    assignableUsers = [];

    projectLabels = [];

    issueLabelMap = {};

    labelsLoadVersion++;

    if (projectChanged) {

        clearAllFilters();

        realtimePending = false;

        subscribeRealtimeProject(null);
    }

    destroySortables();

    $("kanbanBoard").innerHTML = "";

    $("projectName").textContent =
        "Đang tải dự án...";

    updateBoardPermissions();

    updateStatistics();

    if (!projectId) {

        subscribeRealtimeProject(null);

        $("projectName").textContent =
            "Chọn dự án để bắt đầu";

        renderLabelFilter();

        renderAssigneeFilter();

        boardLoading = false;

        updateBoardPermissions();

        history.replaceState(

            null,

            "",

            "/kanban.html"
        );

        return;
    }

    const requestedId = projectId;

    try {

        const result = await api(

            `/api/kanban/${requestedId}`
        );

        if (version !== loadVersion) return;

        board = result;

        $("projectName").textContent =

            board.projectKey +

            " - " +

            board.projectName;

        updateBoardPermissions();

        updateStatistics();

        subscribeRealtimeProject(requestedId);

        await loadProjectLabels();

        if (version !== loadVersion) return;

        if (canAssign()) {

            const users = await api(

                `/api/kanban/${requestedId}/assignable-users`
            );

            if (version !== loadVersion) return;

            assignableUsers = users;
        }

        history.replaceState(

            null,

            "",

            `/kanban.html?projectId=${requestedId}`
        );

    } catch (error) {

        if (version !== loadVersion) return;

        board = null;

        assignableUsers = [];

        projectLabels = [];

        issueLabelMap = {};

        subscribeRealtimeProject(null);

        $("kanbanBoard").innerHTML = "";

        $("projectName").textContent =
            "Không thể tải dự án";

        updateStatistics();

        showMessage(error.message, "danger");

    } finally {

        if (version === loadVersion) {

            boardLoading = false;

            renderLabelFilter();

            renderAssigneeFilter();

            if (board && !projectChanged) {

                const labelExists = Array.from(

                    $("labelFilter").options

                ).some(option =>

                    option.value === selectedLabel
                );

                const assigneeExists = Array.from(

                    $("assigneeFilter").options

                ).some(option =>

                    option.value === selectedAssignee
                );

                $("labelFilter").value =

                    labelExists ? selectedLabel : "";

                $("assigneeFilter").value =

                    assigneeExists ? selectedAssignee : "";
            }

            updateBoardPermissions();

            renderBoard();

            if (pendingIssueId && board) {

                const issueId = pendingIssueId;

                pendingIssueId = null;

                const issue = findIssue(issueId);

                if (issue) {

                    openIssueModal(issueId);

                } else {

                    showMessage(

                        "Không tìm thấy công việc hoặc bạn không có quyền truy cập",

                        "warning"
                    );
                }
            }
        }
    }
}

// =========================
// THỐNG KÊ
// =========================

function updateStatistics() {

    const columns = board?.columns || [];

    const count = category => columns

        .filter(column =>

            column.statusCategory === category
        )

        .reduce(

            (total, column) =>

                total + column.issues.length,

            0
        );

    $("totalCount").textContent = columns

        .reduce(

            (total, column) =>

                total + column.issues.length,

            0
        );

    $("progressCount").textContent =
        count("IN_PROGRESS");

    $("reviewCount").textContent =
        count("REVIEW");

    $("doneCount").textContent =
        count("DONE");
}

// =========================
// HIỂN THỊ KANBAN BOARD
// =========================

function renderBoard() {

    if (realtimeDragging) return;

    destroySortables();

    if (!board) {

        $("kanbanBoard").innerHTML = "";

        return;
    }

    $("kanbanBoard").innerHTML = board.columns

        .map(column => {

            const color =

                COLUMN_COLORS[column.statusCategory]

                || "secondary";

            const issues =
                column.issues.filter(filterIssue);

            return `

                <div class="col-10 col-md-6 col-xl-3">

                    <div class="card bg-body-secondary border-0 h-100">

                        <div class="card-header bg-transparent
                                    border-top border-4 border-${color}
                                    d-flex align-items-center gap-2">

                            <strong>

                                ${escapeHtml(column.name)}

                            </strong>

                            <span class="badge text-bg-${color}">

                                ${issues.length}

                            </span>

                            ${canConfigure() ? `

                                <button type="button"
                                        class="btn btn-sm btn-light ms-auto"
                                        data-rename="${escapeHtml(column.columnId)}">

                                    <i class="bi bi-pencil"></i>

                                </button>

                            ` : ""}

                        </div>

                        <div class="kanban-task-list
                                    card-body p-2 pb-5
                                    d-flex flex-column gap-2 flex-grow-1"
                             data-column-id="${escapeHtml(column.columnId)}">

                            ${issues.map(renderIssue).join("")}

                            ${issues.length === 0 ? `

                                <div class="empty-placeholder
                                            text-secondary text-center
                                            small py-5 border rounded">

                                    ${hasFilter()
                                        ? "Không có công việc phù hợp"
                                        : "Chưa có công việc"}

                                </div>

                            ` : ""}

                        </div>

                    </div>

                </div>
            `;

        }).join("");

    initializeDragDrop();
}

// =========================
// HIỂN THỊ THẺ CÔNG VIỆC
// =========================

function renderIssue(issue) {

    const editable = canEdit(issue);

    const draggable = editable && !hasFilter();

    const priorityColor =

        PRIORITY_COLORS[issue.priority]

        || "secondary";

    const typeIcon =

        TYPE_ICONS[issue.issueType]

        || "check-square";

    const labelHtml =
        renderIssueLabels(issue.issueId);

    const overdue = isIssueOverdue(issue);

    return `

        <div class="issue-card card border-0 shadow-sm
                    ${draggable ? "draggable-issue" : ""}"
             data-issue-id="${escapeHtml(issue.issueId)}">

            <div class="card-body p-3">

                <div class="d-flex align-items-center gap-2 mb-2">

                    <i class="bi bi-${typeIcon} text-primary"></i>

                    <small class="text-secondary text-break">

                        ${escapeHtml(issue.issueKey)}

                    </small>

                    ${draggable ? `

                        <i class="bi bi-grip-vertical
                                  ms-auto text-secondary drag-handle"></i>

                    ` : ""}

                </div>

                <button type="button"
                        class="btn btn-link text-start
                               text-decoration-none text-dark
                               fw-semibold p-0 mb-3"
                        data-open-issue="${escapeHtml(issue.issueId)}">

                    ${escapeHtml(issue.title)}

                </button>

                <div class="d-flex flex-wrap gap-2 mb-3">

                    <span class="badge text-bg-light">

                        ${escapeHtml(issue.issueType)}

                    </span>

                    <span class="badge text-bg-${priorityColor}">

                        ${escapeHtml(issue.priority)}

                    </span>

                    ${overdue ? `

                        <span class="badge text-bg-danger">

                            Quá hạn

                        </span>

                    ` : ""}

                </div>

                ${labelHtml ? `

                    <div class="d-flex flex-wrap mb-2">

                        ${labelHtml}

                    </div>

                ` : ""}

                ${issue.dueDate ? `

                    <div class="small mb-2
                                ${overdue
                                    ? "text-danger fw-semibold"
                                    : "text-secondary"}">

                        <i class="bi bi-calendar-event me-1"></i>

                        ${formatDate(issue.dueDate)}

                    </div>

                ` : ""}

                <div class="small text-secondary">

                    <i class="bi bi-person-circle me-1"></i>

                    ${escapeHtml(
                        issue.assigneeName ||
                        "Chưa phân công"
                    )}

                </div>

            </div>

        </div>
    `;
}

// =========================
// TÌM CÔNG VIỆC
// =========================

function findIssue(id) {

    return board?.columns

        .flatMap(column => column.issues)

        .find(issue =>

            String(issue.issueId) === String(id)
        );
}

// =========================
// KÉO THẢ CÔNG VIỆC
// =========================

function initializeDragDrop() {

    if (!board
            || currentRole() === "VIEWER"
            || hasFilter()
            || isBoardBusy()) {

        return;
    }

    if (typeof Sortable === "undefined") {

        showMessage(

            "Không tải được thư viện kéo thả",

            "warning"
        );

        return;
    }

    document.querySelectorAll(".kanban-task-list")
        .forEach(element => {

            const sortable = Sortable.create(element, {

                group: "kanban",

                animation: 150,

                draggable: ".draggable-issue",

                handle: ".drag-handle",

                filter: ".empty-placeholder",

                ghostClass: "opacity-50",

                forceFallback: true,

                fallbackOnBody: true,

                emptyInsertThreshold: 30,

                onStart: () => {

                    realtimeDragging = true;

                    updateInteractionState();
                },

                onMove: () =>

                    !busy &&

                    !labelsBusy &&

                    !detailBusy &&

                    !boardLoading &&

                    !hasFilter(),

                onEnd: async event => {

                    try {

                        if (busy
                                || labelsBusy
                                || detailBusy
                                || boardLoading
                                || hasFilter()) {

                            return;
                        }

                        const issueId =
                            event.item.dataset.issueId;

                        const columnId =
                            event.to.dataset.columnId;

                        const issue = findIssue(issueId);

                        if (!canEdit(issue)) {

                            return;
                        }

                        const cards = Array.from(

                            event.to.children

                        ).filter(child =>

                            child.classList.contains(
                                "issue-card"
                            )
                        );

                        const position =
                            cards.indexOf(event.item);

                        if (position < 0) {

                            return;
                        }

                        if (event.from === event.to
                                && event.oldIndex === event.newIndex) {

                            return;
                        }

                        await moveIssue(

                            issueId,

                            columnId,

                            position
                        );

                    } catch (error) {

                        showMessage(error.message, "danger");

                    } finally {

                        realtimeDragging = false;

                        updateInteractionState();

                        renderBoard();
                    }
                }
            });

            sortables.push(sortable);
        });
}

// =========================
// CẬP NHẬT VỊ TRÍ CÔNG VIỆC
// =========================

async function moveIssue(
    issueId,
    columnId,
    position
) {

    if (busy
            || labelsBusy
            || detailBusy
            || boardLoading
            || hasFilter()) {

        return;
    }

    const id = projectId;

    busy = true;

    updateInteractionState();

    try {

        await api(

            `/api/projects/${id}/issues/${issueId}/move`,

            "PATCH",

            {
                columnId: Number(columnId),

                position: position
            }
        );

        showMessage(

            "Cập nhật vị trí công việc thành công"
        );

    } catch (error) {

        showMessage(error.message, "danger");

    } finally {

        busy = false;

        try {

            await loadBoard(id);

        } finally {

            updateInteractionState();
        }
    }
}

// =========================
// DANH SÁCH NGƯỜI THỰC HIỆN
// =========================

function userOptions(
    selectedId,
    selectedName
) {

    const users = [...assignableUsers];

    if (selectedId != null

            && !users.some(user =>

                String(user.userId) === String(selectedId)
            )) {

        users.push({

            userId: selectedId,

            fullName: selectedName ||
                "Người dùng hiện tại",

            jobPosition: ""
        });
    }

    return '<option value="">Chưa phân công</option>'

        +

        users.map(user => `

            <option value="${escapeHtml(user.userId)}">

                ${escapeHtml(user.fullName)}

                ${user.jobPosition

                    ? " - " + escapeHtml(user.jobPosition)

                    : ""}

            </option>

        `).join("");
}

// =========================
// PHÂN QUYỀN FORM
// =========================

function setFormPermissions(editable) {

    [

        "issueTitle",

        "description",

        "issueType",

        "priority",

        "startDate",

        "dueDate"

    ].forEach(id => {

        $(id).disabled = !editable;
    });

    $("assigneeId").disabled =
        !editable || !canAssign();

    $("reviewerId").disabled =
        !editable || !canAssign();

    $("saveButton").classList.toggle(

        "d-none",

        !editable
    );
}

// =========================
// TẠO CÔNG VIỆC
// =========================

function openCreateModal() {

    if (!canCreate() || isBoardBusy()) {

        return;
    }

    hideIssueDetails();

    hideIssueLabelPanel();

    $("issueForm").reset();

    $("issueId").value = "";

    $("modalTitle").textContent =
        "Tạo công việc";

    $("issueType").value = "TASK";

    $("priority").value = "MEDIUM";

    $("assigneeId").innerHTML =
        userOptions(null, null);

    $("reviewerId").innerHTML =
        userOptions(null, null);

    $("deleteButton").classList.add("d-none");

    $("formMessage").classList.add("d-none");

    setFormPermissions(true);

    issueModal.show();
}

// =========================
// CHI TIẾT CÔNG VIỆC
// =========================

function openIssueModal(id) {

    if (isBoardBusy()) {

        return;
    }

    const issue = findIssue(id);

    if (!issue) return;

    $("issueId").value = issue.issueId;

    $("modalTitle").textContent =
        issue.issueKey;

    $("issueTitle").value =
        issue.title;

    $("description").value =
        issue.description || "";

    $("issueType").value =
        issue.issueType;

    $("priority").value =
        issue.priority;

    $("startDate").value =
        issue.startDate || "";

    $("dueDate").value =
        issue.dueDate || "";

    $("assigneeId").innerHTML =

        userOptions(

            issue.assigneeId,

            issue.assigneeName
        );

    $("reviewerId").innerHTML =

        userOptions(

            issue.reviewerId,

            issue.reviewerName
        );

    $("assigneeId").value =
        issue.assigneeId ?? "";

    $("reviewerId").value =
        issue.reviewerId ?? "";

    $("deleteButton").classList.toggle(

        "d-none",

        !canDelete()
    );

    $("formMessage").classList.add("d-none");

    setFormPermissions(

        canEdit(issue)
    );

    renderIssueLabelPanel(issue);

    issueModal.show();

    showIssueDetails(issue);
}

// =========================
// LƯU CÔNG VIỆC
// =========================

async function saveIssue(event) {

    event.preventDefault();

    if (isBoardBusy()) {

        return;
    }

    const id = $("issueId").value;

    if (id && !canEdit(findIssue(id))) return;

    if (!id && !canCreate()) return;

    const currentProjectId = projectId;

    const data = {

        title: $("issueTitle").value.trim(),

        description: $("description").value.trim(),

        issueType: $("issueType").value,

        priority: $("priority").value,

        assigneeId: $("assigneeId").value

            ? Number($("assigneeId").value)

            : null,

        reviewerId: $("reviewerId").value

            ? Number($("reviewerId").value)

            : null,

        startDate: $("startDate").value || null,

        dueDate: $("dueDate").value || null
    };

    busy = true;

    $("saveButton").disabled = true;

    updateInteractionState();

    try {

        if (!data.title) {

            throw new Error(

                "Tiêu đề không được để trống"
            );
        }

        if (data.startDate
                && data.dueDate
                && data.dueDate < data.startDate) {

            throw new Error(

                "Hạn hoàn thành không hợp lệ"
            );
        }

        await api(

            id

                ? `/api/projects/${currentProjectId}/issues/${id}`

                : `/api/projects/${currentProjectId}/issues`,

            id ? "PUT" : "POST",

            data
        );

        issueModal.hide();

        showMessage(

            id

                ? "Cập nhật công việc thành công"

                : "Tạo công việc thành công"
        );

        busy = false;

        await loadBoard(currentProjectId);

    } catch (error) {

        $("formMessage").textContent =
            error.message;

        $("formMessage").classList.remove("d-none");

    } finally {

        busy = false;

        $("saveButton").disabled = false;

        updateInteractionState();
    }
}

// =========================
// XÓA CÔNG VIỆC
// =========================

async function deleteIssue() {

    if (!canDelete() || isBoardBusy()) {

        return;
    }

    const id = $("issueId").value;

    if (!id) return;

    if (!confirm(

        "Xóa vĩnh viễn công việc và dữ liệu liên quan?"

    )) return;

    const currentProjectId = projectId;

    busy = true;

    $("deleteButton").disabled = true;

    updateInteractionState();

    try {

        await api(

            `/api/projects/${currentProjectId}/issues/${id}`,

            "DELETE"
        );

        issueModal.hide();

        showMessage("Xóa công việc thành công");

        busy = false;

        await loadBoard(currentProjectId);

    } catch (error) {

        $("formMessage").textContent =
            error.message;

        $("formMessage").classList.remove("d-none");

    } finally {

        busy = false;

        $("deleteButton").disabled = false;

        updateInteractionState();
    }
}

// =========================
// ĐỔI TÊN CỘT KANBAN
// =========================

async function renameColumn(id) {

    if (!canConfigure() || isBoardBusy()) {

        return;
    }

    const column = board.columns.find(item =>

        String(item.columnId) === String(id)
    );

    if (!column) return;

    const name = prompt(

        "Nhập tên cột mới",

        column.name
    );

    if (name === null || !name.trim()) return;

    const currentProjectId = projectId;

    busy = true;

    updateInteractionState();

    try {

        await api(

            `/api/kanban/${currentProjectId}/columns/${id}`,

            "PATCH",

            {
                name: name.trim()
            }
        );

        showMessage("Đổi tên cột thành công");

        busy = false;

        await loadBoard(currentProjectId);

    } catch (error) {

        showMessage(error.message, "danger");

    } finally {

        busy = false;

        updateInteractionState();
    }
}

// =========================
// XỬ LÝ SỰ KIỆN
// =========================

function bindEvents() {

    $("projectSelect").addEventListener(

        "change",

        async () => {

            if (isBoardBusy()) {

                $("projectSelect").value =
                    projectId || "";

                return;
            }

            clearAllFilters();

            $("message").classList.add("d-none");

            hideIssueLabelPanel();

            hideIssueDetails();

            pendingIssueId = null;

            await loadBoard(

                $("projectSelect").value
            );
        }
    );

    $("searchInput").addEventListener(

        "input",

        () => {

            if (!isBoardBusy()) {

                renderBoard();
            }
        }
    );

    [

        "priorityFilter",

        "assigneeFilter",

        "deadlineFilter"

    ].forEach(id => {

        $(id).addEventListener(

            "change",

            () => {

                if (!isBoardBusy()) {

                    renderBoard();
                }
            }
        );
    });

    $("clearFiltersButton").addEventListener(

        "click",

        () => {

            if (isBoardBusy()) return;

            clearAllFilters();

            renderBoard();
        }
    );

    $("createButton").addEventListener(

        "click",

        openCreateModal
    );

    $("issueForm").addEventListener(

        "submit",

        saveIssue
    );

    $("deleteButton").addEventListener(

        "click",

        deleteIssue
    );

    $("kanbanBoard").addEventListener(

        "click",

        event => {

            if (isBoardBusy()) return;

            const issueButton = event.target.closest(

                "[data-open-issue]"
            );

            if (issueButton) {

                openIssueModal(

                    issueButton.dataset.openIssue
                );

                return;
            }

            const renameButton = event.target.closest(

                "[data-rename]"
            );

            if (renameButton) {

                renameColumn(

                    renameButton.dataset.rename
                );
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