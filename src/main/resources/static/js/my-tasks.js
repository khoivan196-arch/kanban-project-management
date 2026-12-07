let currentUser = null;

let csrf = null;

let tasks = [];

let loading = false;

const $ = id => document.getElementById(id);

const STATUS_COLORS = {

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
// KHỞI TẠO TRANG
// =========================

document.addEventListener("DOMContentLoaded", async () => {

    try {

        currentUser = await api("/api/auth/me");

        if (!canAccessMyTasks()) {

            window.location.replace("/kanban.html");

            return;

        }

        renderCurrentUser();

        await loadCsrf();

        bindEvents();

        await loadMyTasks();

    } catch (error) {

        showMessage(error.message, "danger");

    }

});

// =========================
// KIỂM TRA QUYỀN
// =========================

function canAccessMyTasks() {

    if (!currentUser) return false;

    const systemRole = String(
        currentUser.systemRole || ""
    ).toUpperCase();

    const jobPosition = String(
        currentUser.jobPosition || ""
    ).trim().toUpperCase();

    return systemRole !== "ADMIN"

        && jobPosition !== "CLIENT";

}

// =========================
// GỌI API
// =========================

async function api(url) {

    const response = await fetch(url, {

        method: "GET",

        credentials: "same-origin",

        cache: "no-store",

        headers: {

            "Accept": "application/json"

        }

    });

    if (

        response.status === 401

        ||

        (
            response.redirected
            && response.url.includes("/login.html")
        )

    ) {

        window.location.replace("/login.html");

        throw new Error(
            "Phiên đăng nhập đã hết hạn"
        );

    }

    if (!response.ok) {

        const error = await response.json()

            .catch(() => ({}));

        const messages = {

            403: "Bạn không có quyền truy cập",

            404: "Không tìm thấy dữ liệu",

            500: "Lỗi hệ thống"

        };

        throw new Error(

            error.message ||

            messages[response.status] ||

            "Không thể tải dữ liệu"

        );

    }

    return response.json();

}

// =========================
// CSRF VÀ ĐĂNG XUẤT
// =========================

async function loadCsrf() {

    csrf = await api("/api/auth/csrf");

    $("logoutCsrf").name =
        csrf.parameterName;

    $("logoutCsrf").value =
        csrf.token;

    $("logoutButton").disabled = false;

}

// =========================
// THÔNG TIN NGƯỜI DÙNG
// =========================

function renderCurrentUser() {

    const name = currentUser.fullName

        || currentUser.username

        || "";

    $("currentUserName").textContent = name;

    $("sidebarName").textContent = name;

    $("sidebarRole").textContent =

        currentUser.jobPosition || "USER";

}

// =========================
// HIỂN THỊ THÔNG BÁO
// =========================

function showMessage(message, type = "success") {

    $("message").className =
        `alert alert-${type}`;

    $("message").textContent = message;

}

function hideMessage() {

    $("message").classList.add("d-none");

}

// =========================
// XỬ LÝ CHUỖI
// =========================

function escapeHtml(value) {

    return String(value ?? "")

        .replaceAll("&", "&amp;")

        .replaceAll("<", "&lt;")

        .replaceAll(">", "&gt;")

        .replaceAll('"', "&quot;")

        .replaceAll("'", "&#39;");

}

function normalizeText(value) {

    return String(value ?? "")

        .normalize("NFD")

        .replace(/[\u0300-\u036f]/g, "")

        .replace(/đ/g, "d")

        .replace(/Đ/g, "D")

        .trim()

        .toLowerCase();

}

// =========================
// XỬ LÝ NGÀY THÁNG
// =========================

function localDateString(date) {

    const parts = new Intl.DateTimeFormat("en-CA", {

        timeZone: "Asia/Ho_Chi_Minh",

        year: "numeric",

        month: "2-digit",

        day: "2-digit"

    }).formatToParts(date);

    const year = parts.find(
        part => part.type === "year"
    ).value;

    const month = parts.find(
        part => part.type === "month"
    ).value;

    const day = parts.find(
        part => part.type === "day"
    ).value;

    return `${year}-${month}-${day}`;

}

function formatDate(value) {

    if (!value) return "Chưa thiết lập";

    const date = String(value).slice(0, 10);

    const parts = date.split("-");

    if (parts.length !== 3) return date;

    return `${parts[2]}/${parts[1]}/${parts[0]}`;

}

function isOverdue(task) {

    if (!task.dueDate) return false;

    if (task.statusCategory === "DONE") {

        return false;

    }

    return String(task.dueDate).slice(0, 10)

        < localDateString(new Date());

}

// =========================
// TRẠNG THÁI LOADING
// =========================

function setLoading(value) {

    loading = value;

    $("refreshButton").disabled = value;

    $("clearFiltersButton").disabled = value;

    $("searchInput").disabled = value;

    $("projectFilter").disabled = value;

    $("statusFilter").disabled = value;

    $("priorityFilter").disabled = value;

    $("deadlineFilter").disabled = value;

    $("refreshButton").innerHTML = value

        ? `
            <span class="spinner-border spinner-border-sm me-1"></span>
            Đang tải...
          `

        : `
            <i class="bi bi-arrow-clockwise me-1"></i>
            Làm mới
          `;

}

// =========================
// TẢI CÔNG VIỆC CÁ NHÂN
// =========================

async function loadMyTasks() {

    if (loading) return;

    setLoading(true);

    hideMessage();

    try {

        const result = await api("/api/my-tasks");

        if (!Array.isArray(result)) {

            throw new Error(
                "Dữ liệu công việc không hợp lệ"
            );

        }

        tasks = result;

        renderProjectFilter();

        renderStatistics();

        renderTasks();

    } catch (error) {

        tasks = [];

        renderProjectFilter();

        renderStatistics();

        renderTasks();

        showMessage(error.message, "danger");

    } finally {

        setLoading(false);

    }

}

// =========================
// THỐNG KÊ CÔNG VIỆC
// =========================

function renderStatistics() {

    const total = tasks.length;

    const progress = tasks.filter(task =>

        task.statusCategory === "IN_PROGRESS"

    ).length;

    const done = tasks.filter(task =>

        task.statusCategory === "DONE"

    ).length;

    const overdue = tasks.filter(

        isOverdue

    ).length;

    const rate = total === 0

        ? 0

        : Math.round(done * 1000 / total) / 10;

    $("totalCount").textContent = total;

    $("progressCount").textContent = progress;

    $("doneCount").textContent = done;

    $("overdueCount").textContent = overdue;

    $("completionRate").textContent =

        `${rate}%`;

    $("completionBar").style.width =

        `${rate}%`;

    $("completionProgress").setAttribute(

        "aria-valuenow",

        String(rate)

    );

    $("completionText").textContent =

        `Đã hoàn thành ${done}/${total} công việc`;

}

// =========================
// DANH SÁCH DỰ ÁN
// =========================

function renderProjectFilter() {

    const select = $("projectFilter");

    const previousValue = select.value;

    const projects = new Map();

    tasks.forEach(task => {

        projects.set(

            String(task.projectId),

            {

                projectId: task.projectId,

                projectKey: task.projectKey,

                projectName: task.projectName

            }

        );

    });

    const projectList = Array.from(

        projects.values()

    ).sort((a, b) =>

        String(a.projectName || "")

            .localeCompare(

                String(b.projectName || ""),

                "vi"

            )

    );

    select.innerHTML =

        '<option value="">Tất cả dự án</option>'

        +

        projectList.map(project => `

            <option value="${escapeHtml(project.projectId)}">

                ${escapeHtml(project.projectKey)}

                -

                ${escapeHtml(project.projectName)}

            </option>

        `).join("");

    const exists = Array.from(select.options)

        .some(option =>

            option.value === previousValue

        );

    select.value = exists ? previousValue : "";

}

// =========================
// LỌC DEADLINE
// =========================

function matchesDeadline(task) {

    const selected = $("deadlineFilter").value;

    if (!selected) return true;

    const dueDate = task.dueDate

        ? String(task.dueDate).slice(0, 10)

        : "";

    if (selected === "NO_DEADLINE") {

        return !dueDate;

    }

    if (!dueDate

            || task.statusCategory === "DONE") {

        return false;

    }

    const now = new Date();

    const today = localDateString(now);

    const nextDate = new Date(

        now.getTime() + 7 * 86400000

    );

    const nextSevenDays =

        localDateString(nextDate);

    switch (selected) {

        case "OVERDUE":

            return dueDate < today;

        case "TODAY":

            return dueDate === today;

        case "NEXT_7_DAYS":

            return dueDate > today

                && dueDate <= nextSevenDays;

        default:

            return true;

    }

}

// =========================
// KẾT HỢP BỘ LỌC
// =========================

function filterTask(task) {

    const keyword = normalizeText(

        $("searchInput").value

    );

    const project = $("projectFilter").value;

    const status = $("statusFilter").value;

    const priority = $("priorityFilter").value;

    const matchesKeyword =

        !keyword

        ||

        normalizeText(task.title).includes(keyword)

        ||

        normalizeText(task.issueKey).includes(keyword);

    const matchesProject =

        !project

        ||

        String(task.projectId) === project;

    const matchesStatus =

        !status

        ||

        task.statusCategory === status;

    const matchesPriority =

        !priority

        ||

        task.priority === priority;

    return matchesKeyword

        && matchesProject

        && matchesStatus

        && matchesPriority

        && matchesDeadline(task);

}

// =========================
// HIỂN THỊ DANH SÁCH TASK
// =========================

function renderTasks() {

    const filteredTasks = tasks.filter(

        filterTask

    );

    $("resultCount").textContent =

        `${filteredTasks.length} công việc`;

    if (!filteredTasks.length) {

        $("taskTableBody").innerHTML = `

            <tr>

                <td colspan="8"
                    class="text-center text-secondary py-5">

                    <i class="bi bi-inbox fs-1 d-block mb-3"></i>

                    ${tasks.length === 0

                        ? "Bạn chưa có công việc được giao"

                        : "Không có công việc phù hợp với bộ lọc"}

                </td>

            </tr>

        `;

        return;

    }

    $("taskTableBody").innerHTML =

        filteredTasks.map(renderTaskRow).join("");

}

// =========================
// HIỂN THỊ TỪNG TASK
// =========================

function renderTaskRow(task) {

    const statusColor =

        STATUS_COLORS[task.statusCategory]

        || "secondary";

    const priorityColor =

        PRIORITY_COLORS[task.priority]

        || "secondary";

    const typeIcon =

        TYPE_ICONS[task.issueType]

        || "check-square";

    const overdue = isOverdue(task);

    const taskUrl =

        "/kanban.html?projectId="

        + encodeURIComponent(task.projectId)

        + "&issueId="

        + encodeURIComponent(task.issueId);

    return `

        <tr>

            <td class="ps-3 text-nowrap">

                <span class="text-primary fw-semibold">

                    ${escapeHtml(task.issueKey)}

                </span>

            </td>

            <td>

                <div class="fw-semibold">

                    ${escapeHtml(task.title)}

                </div>

                ${overdue ? `

                    <span class="badge text-bg-danger mt-1">

                        Quá hạn

                    </span>

                ` : ""}

            </td>

            <td>

                <div class="fw-semibold">

                    ${escapeHtml(task.projectKey)}

                </div>

                <small class="text-secondary">

                    ${escapeHtml(task.projectName)}

                </small>

            </td>

            <td class="text-nowrap">

                <i class="bi bi-${typeIcon} text-primary me-1"></i>

                ${escapeHtml(task.issueType)}

            </td>

            <td>

                <span class="badge text-bg-${statusColor}">

                    ${escapeHtml(

                        task.columnName

                        || task.statusCategory

                    )}

                </span>

            </td>

            <td>

                <span class="badge text-bg-${priorityColor}">

                    ${escapeHtml(task.priority)}

                </span>

            </td>

            <td class="text-nowrap">

                <span class="${overdue

                    ? "text-danger fw-semibold"

                    : "text-secondary"}">

                    ${escapeHtml(formatDate(task.dueDate))}

                </span>

            </td>

            <td>

                <a href="${escapeHtml(taskUrl)}"

                   class="btn btn-outline-primary btn-sm text-nowrap">

                    <i class="bi bi-box-arrow-up-right me-1"></i>

                    Mở

                </a>

            </td>

        </tr>

    `;

}

// =========================
// XÓA BỘ LỌC
// =========================

function clearFilters() {

    $("searchInput").value = "";

    $("projectFilter").value = "";

    $("statusFilter").value = "";

    $("priorityFilter").value = "";

    $("deadlineFilter").value = "";

    renderTasks();

}

// =========================
// XỬ LÝ SỰ KIỆN
// =========================

function bindEvents() {

    $("refreshButton").addEventListener(

        "click",

        loadMyTasks

    );

    $("searchInput").addEventListener(

        "input",

        renderTasks

    );

    [

        "projectFilter",

        "statusFilter",

        "priorityFilter",

        "deadlineFilter"

    ].forEach(id => {

        $(id).addEventListener(

            "change",

            renderTasks

        );

    });

    $("clearFiltersButton").addEventListener(

        "click",

        clearFilters

    );

    $("dashboardButton").addEventListener(

        "click",

        () => {

            showMessage(

                "Dashboard đang được phát triển",

                "info"

            );

        }

    );

}