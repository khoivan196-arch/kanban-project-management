
(function () {

    "use strict";

    const $ = id => document.getElementById(id);

    let currentUser = null;

    let csrf = null;

    let projects = [];

    let projectId = null;

    let dashboardData = null;

    let loading = false;

    let loadVersion = 0;

    let refreshTimer = null;

    let realtimeClient = null;

    let realtimeSubscription = null;

    let closing = false;

    let statusChart = null;

    let priorityChart = null;

    let memberChart = null;

    const STATUS_COLORS = {
        TODO: "secondary",
        IN_PROGRESS: "primary",
        REVIEW: "warning",
        DONE: "success"
    };

    const STATUS_LABELS = {
        TODO: "To Do",
        IN_PROGRESS: "In Progress",
        REVIEW: "Review",
        DONE: "Done"
    };

    const PRIORITY_COLORS = {
        HIGHEST: "danger",
        HIGH: "danger",
        MEDIUM: "warning",
        LOW: "primary",
        LOWEST: "secondary"
    };

    const PRIORITY_LABELS = {
        HIGHEST: "Highest",
        HIGH: "High",
        MEDIUM: "Medium",
        LOW: "Low",
        LOWEST: "Lowest"
    };

    const ROLE_LABELS = {
        ADMIN: "Administrator",
        OWNER_PM: "Project Owner",
        TEAM_LEAD: "Team Lead",
        MEMBER: "Member",
        VIEWER: "Viewer"
    };

    const PROJECT_STATUS_LABELS = {
        PLANNING: "Đang lập kế hoạch",
        IN_PROGRESS: "Đang thực hiện",
        ON_HOLD: "Tạm dừng",
        COMPLETED: "Đã hoàn thành",
        CANCELLED: "Đã hủy"
    };

    const PROJECT_STATUS_COLORS = {
        PLANNING: "secondary",
        IN_PROGRESS: "primary",
        ON_HOLD: "warning",
        COMPLETED: "success",
        CANCELLED: "danger"
    };

    async function api(url, method = "GET") {

        const headers = {
            Accept: "application/json"
        };

        if (method !== "GET" && csrf) {
            headers[csrf.headerName] = csrf.token;
        }

        const response = await fetch(url, {
            method,
            headers,
            credentials: "same-origin",
            cache: "no-store"
        });

        if (response.status === 401 || response.redirected) {

            window.location.href = "/login.html";

            throw new Error("Phiên đăng nhập đã hết hạn");
        }

        if (!response.ok) {

            let message = "Không thể tải dữ liệu";

            try {

                const error = await response.json();

                message = error.message || error.error || message;

            } catch (_) {
            }

            const error = new Error(message);

            error.status = response.status;

            throw error;
        }

        if (response.status === 204) {
            return null;
        }

        return response.json();
    }

    function escapeHtml(value) {

        return String(value ?? "")
            .replace(/&/g, "&amp;")
            .replace(/</g, "&lt;")
            .replace(/>/g, "&gt;")
            .replace(/"/g, "&quot;")
            .replace(/'/g, "&#39;");
    }

    function setText(id, value) {

        const element = $(id);

        if (element) {
            element.textContent = value ?? "--";
        }
    }

    function setVisible(id, visible) {

        const element = $(id);

        if (element) {
            element.classList.toggle("d-none", !visible);
        }
    }

    function formatDate(value) {

        if (!value) {
            return "--";
        }

        const parts = String(value).split("-");

        if (parts.length !== 3) {
            return value;
        }

        return `${parts[2]}/${parts[1]}/${parts[0]}`;
    }

    function formatPercent(value) {

        return Number(value || 0).toLocaleString("vi-VN", {
            maximumFractionDigits: 2
        }) + "%";
    }

    function showMessage(message, type = "danger") {

        const element = $("dashboardMessage");

        element.className = `alert alert-${type} mb-3`;

        element.textContent = message;
    }

    function clearMessage() {

        const element = $("dashboardMessage");

        element.className = "d-none";

        element.textContent = "";
    }

    function isAdmin() {

        return currentUser?.systemRole === "ADMIN";
    }

    function isClient() {

        return !isAdmin()
            && currentUser?.jobPosition === "CLIENT";
    }

    function applyPermissions(role = null) {

        const admin = isAdmin();

        const viewer = isClient() || role === "VIEWER";

        const staff = !viewer;

        setVisible("workspacesButton", staff);

        setVisible("projectsButton", staff);

        setVisible("myTasksButton", staff && !admin);

        setVisible("usersButton", admin);

        setVisible("settingsButton", admin);

        setVisible("notificationSidebarLink", staff);

        setVisible("notificationBell", staff);

        setText(
            "sidebarRole",
            ROLE_LABELS[role]
                || (admin ? "Administrator" : "--")
        );
    }

    function renderCurrentUser() {

        setText(
            "currentUserName",
            currentUser.fullName
        );

        setText(
            "currentUserRole",
            isAdmin()
                ? "Administrator"
                : currentUser.jobPosition
        );

        applyPermissions();
    }

    function updateLoadingState() {

        $("dashboardProjectSelect").disabled =
            loading || projects.length === 0;

        $("refreshDashboardButton").disabled =
            loading || !projectId;
    }

    function destroyCharts() {

        if (statusChart) {

            statusChart.destroy();

            statusChart = null;
        }

        if (priorityChart) {

            priorityChart.destroy();

            priorityChart = null;
        }

        if (memberChart) {

            memberChart.destroy();

            memberChart = null;
        }
    }

    function clearDashboard() {

        dashboardData = null;

        destroyCharts();

        setVisible("dashboardContent", false);

        setText("dashboardWorkspaceName", "--");

        setText("sidebarRole", "--");
    }

    async function loadProjects() {

        projects = await api("/api/dashboard/projects");

        const select = $("dashboardProjectSelect");

        select.replaceChildren();

        if (!projects.length) {

            const option = new Option(
                "Không có dự án",
                ""
            );

            select.add(option);

            projectId = null;

            unsubscribeProject();

            clearDashboard();

            setVisible("dashboardLoading", false);

            setVisible("dashboardEmpty", true);

            updateLoadingState();

            return;
        }

        projects.forEach(project => {

            const option = new Option(
                `${project.projectKey} - ${project.projectName}`,
                String(project.projectId)
            );

            select.add(option);
        });

        const requestedId = new URLSearchParams(
            window.location.search
        ).get("projectId");

        const selected = projects.find(project =>
            String(project.projectId) === String(projectId)
        ) || projects.find(project =>
            String(project.projectId) === requestedId
        ) || projects[0];

        projectId = String(selected.projectId);

        select.value = projectId;

        setVisible("dashboardEmpty", false);

        updateLoadingState();

        await loadDashboard(true);
    }

    async function loadDashboard(showLoading = false) {

        if (!projectId || loading || closing) {
            return;
        }

        const requestedProjectId = projectId;

        const version = ++loadVersion;

        loading = true;

        clearMessage();

        updateLoadingState();

        if (showLoading) {

            setVisible("dashboardLoading", true);

            setVisible("dashboardContent", false);
        }

        try {

            const data = await api(
                `/api/dashboard/${encodeURIComponent(requestedProjectId)}`
            );

            if (
                version !== loadVersion
                || requestedProjectId !== projectId
                || closing
            ) {
                return;
            }

            dashboardData = data;

            setVisible("dashboardLoading", false);

            setVisible("dashboardEmpty", false);

            setVisible("dashboardContent", true);

            renderDashboard(data);

            subscribeProject();

        } catch (error) {

            if (version !== loadVersion) {
                return;
            }

            if (error.status === 403 || error.status === 404) {

                unsubscribeProject();

                clearDashboard();

                projectId = null;

                projects = projects.filter(project =>
                    String(project.projectId) !== requestedProjectId
                );

                const select = $("dashboardProjectSelect");

                select.replaceChildren(
                    new Option("Chọn dự án", "")
                );

                projects.forEach(project => {

                    select.add(new Option(
                        `${project.projectKey} - ${project.projectName}`,
                        String(project.projectId)
                    ));
                });

                setVisible(
                    "dashboardEmpty",
                    projects.length === 0
                );

                showMessage(
                    "Dự án không tồn tại hoặc bạn không còn quyền truy cập."
                );

            } else {

                showMessage(error.message);
            }

        } finally {

            if (version === loadVersion) {

                loading = false;

                setVisible("dashboardLoading", false);

                updateLoadingState();
            }
        }
    }

    function renderDashboard(data) {

        setText(
            "dashboardProjectName",
            `${data.projectKey} - ${data.projectName}`
        );

        setText(
            "dashboardWorkspaceName",
            data.workspaceName
        );

        const projectStatus = $("dashboardProjectStatus");

        projectStatus.textContent =
            PROJECT_STATUS_LABELS[data.projectStatus]
            || data.projectStatus;

        projectStatus.className =
            `badge bg-${PROJECT_STATUS_COLORS[data.projectStatus] || "secondary"}`;

        setText(
            "dashboardStartDate",
            formatDate(data.startDate)
        );

        setText(
            "dashboardEndDate",
            formatDate(data.endDate)
        );

        setText(
            "dashboardTotalMembers",
            data.totalMembers
        );

        setText(
            "dashboardUnassigned",
            data.unassignedIssues
        );

        setText(
            "dashboardTotalIssues",
            data.totalIssues
        );

        setText(
            "dashboardInProgress",
            data.inProgressIssues
        );

        setText(
            "dashboardDone",
            data.doneIssues
        );

        setText(
            "dashboardOverdue",
            data.overdueIssues
        );

        setText(
            "dashboardOverdueCount",
            data.overdueIssues
        );

        setText(
            "dashboardUpcomingCount",
            data.upcomingIssues
        );

        $("openKanbanButton").href =
            `/kanban.html?projectId=${encodeURIComponent(data.projectId)}`;

        applyPermissions(data.currentRole);

        renderProgress(data);

        renderMemberTable(data.memberStatistics || []);

        renderIssueTable(
            "dashboardOverdueTable",
            data.overdueList || [],
            true
        );

        renderIssueTable(
            "dashboardUpcomingTable",
            data.upcomingList || [],
            false
        );

        try {

            renderCharts(data);

        } catch (error) {

            console.error("Dashboard chart error:", error);

            showMessage(
                "Không thể tải biểu đồ. Hãy kiểm tra kết nối CDN Chart.js.",
                "warning"
            );
        }

        setText(
            "dashboardLastUpdated",
            new Date().toLocaleString("vi-VN", {
                timeZone: "Asia/Ho_Chi_Minh"
            })
        );
    }

    function renderProgress(data) {

        const rate = Math.min(
            100,
            Math.max(0, Number(data.completionRate) || 0)
        );

        setText(
            "dashboardCompletionRate",
            formatPercent(rate)
        );

        $("dashboardProgressBar").style.width =
            `${rate}%`;

        $("dashboardProgress").setAttribute(
            "aria-valuenow",
            String(rate)
        );

        setText(
            "dashboardProgressText",
            `${data.doneIssues}/${data.totalIssues} công việc đã hoàn thành`
        );
    }

    function renderCharts(data) {

        destroyCharts();

        if (typeof Chart === "undefined") {

            throw new Error("Chart.js chưa được tải");
        }

        renderStatusChart(data);

        renderPriorityChart(data);

        renderMemberChart(data.memberStatistics || []);
    }

    function renderStatusChart(data) {

        const hasIssues = Number(data.totalIssues) > 0;

        setVisible("dashboardStatusChart", hasIssues);

        setVisible("dashboardStatusEmpty", !hasIssues);

        if (!hasIssues) {
            return;
        }

        const statistics = data.statusStatistics || {};

        statusChart = new Chart(
            $("dashboardStatusChart"),
            {
                type: "doughnut",

                data: {
                    labels: [
                        "To Do",
                        "In Progress",
                        "Review",
                        "Done"
                    ],

                    datasets: [{
                        data: [
                            statistics.TODO || 0,
                            statistics.IN_PROGRESS || 0,
                            statistics.REVIEW || 0,
                            statistics.DONE || 0
                        ],

                        backgroundColor: [
                            "#6c757d",
                            "#0d6efd",
                            "#ffc107",
                            "#198754"
                        ],

                        borderWidth: 2,

                        borderColor: "#ffffff"
                    }]
                },

                options: {
                    responsive: true,

                    cutout: "65%",

                    aspectRatio: 1.5,

                    plugins: {
                        legend: {
                            position: "bottom"
                        },

                        tooltip: {
                            callbacks: {
                                label(context) {

                                    const value = context.raw;

                                    const total = Number(
                                        data.totalIssues
                                    );

                                    const percent = total
                                        ? value * 100 / total
                                        : 0;

                                    return `${context.label}: ${value} (${formatPercent(percent)})`;
                                }
                            }
                        }
                    }
                }
            }
        );
    }

    function renderPriorityChart(data) {

        const hasIssues = Number(data.totalIssues) > 0;

        setVisible("dashboardPriorityChart", hasIssues);

        setVisible("dashboardPriorityEmpty", !hasIssues);

        if (!hasIssues) {
            return;
        }

        const statistics = data.priorityStatistics || {};

        priorityChart = new Chart(
            $("dashboardPriorityChart"),
            {
                type: "bar",

                data: {
                    labels: [
                        "Highest",
                        "High",
                        "Medium",
                        "Low",
                        "Lowest"
                    ],

                    datasets: [{
                        label: "Công việc",

                        data: [
                            statistics.HIGHEST || 0,
                            statistics.HIGH || 0,
                            statistics.MEDIUM || 0,
                            statistics.LOW || 0,
                            statistics.LOWEST || 0
                        ],

                        backgroundColor: [
                            "#b02a37",
                            "#dc3545",
                            "#ffc107",
                            "#0d6efd",
                            "#6c757d"
                        ],

                        borderRadius: 4
                    }]
                },

                options: {
                    indexAxis: "y",

                    responsive: true,

                    aspectRatio: 1.5,

                    plugins: {
                        legend: {
                            display: false
                        }
                    },

                    scales: {
                        x: {
                            beginAtZero: true,

                            ticks: {
                                precision: 0
                            }
                        },

                        y: {
                            grid: {
                                display: false
                            }
                        }
                    }
                }
            }
        );
    }

    function renderMemberChart(members) {

        const hasMembers = members.length > 0;

        setVisible("dashboardMemberChart", hasMembers);

        setVisible("dashboardMemberEmpty", !hasMembers);

        if (!hasMembers) {
            return;
        }

        memberChart = new Chart(
            $("dashboardMemberChart"),
            {
                type: "bar",

                data: {
                    labels: members.map(
                        member => member.fullName
                    ),

                    datasets: [
                        {
                            label: "Hoàn thành",

                            data: members.map(
                                member => member.done
                            ),

                            backgroundColor: "#198754"
                        },

                        {
                            label: "Chưa hoàn thành",

                            data: members.map(
                                member => member.total - member.done
                            ),

                            backgroundColor: "#0d6efd"
                        }
                    ]
                },

                options: {
                    indexAxis: "y",

                    responsive: true,

                    aspectRatio: Math.max(
                        0.7,
                        Math.min(3, 12 / members.length)
                    ),

                    plugins: {
                        legend: {
                            position: "bottom"
                        }
                    },

                    scales: {
                        x: {
                            stacked: true,

                            beginAtZero: true,

                            ticks: {
                                precision: 0
                            }
                        },

                        y: {
                            stacked: true,

                            grid: {
                                display: false
                            }
                        }
                    }
                }
            }
        );
    }

    function renderMemberTable(members) {

        const tbody = $("dashboardMemberTable");

        if (!members.length) {

            tbody.innerHTML = `
                <tr>
                    <td colspan="9"
                        class="text-center text-muted py-4">
                        Chưa có thành viên
                    </td>
                </tr>
            `;

            return;
        }

        tbody.innerHTML = members.map(member => `

            <tr>

                <td class="fw-semibold">
                    ${escapeHtml(member.fullName)}
                </td>

                <td>
                    <span class="badge bg-light text-dark border">
                        ${escapeHtml(
                            ROLE_LABELS[member.projectRole]
                            || member.projectRole
                        )}
                    </span>
                </td>

                <td>${escapeHtml(member.total)}</td>

                <td>${escapeHtml(member.todo)}</td>

                <td class="text-primary">
                    ${escapeHtml(member.inProgress)}
                </td>

                <td class="text-warning">
                    ${escapeHtml(member.review)}
                </td>

                <td class="text-success fw-semibold">
                    ${escapeHtml(member.done)}
                </td>

                <td class="text-danger">
                    ${escapeHtml(member.overdue)}
                </td>

                <td class="text-success fw-semibold">
                    ${formatPercent(member.completionRate)}
                </td>

            </tr>

        `).join("");
    }

    function renderIssueTable(
        tableId,
        issues,
        overdue
    ) {

        const tbody = $(tableId);

        if (!issues.length) {

            tbody.innerHTML = `
                <tr>
                    <td colspan="${overdue ? 7 : 6}"
                        class="text-center text-muted py-4">

                        ${overdue
                            ? "Không có công việc quá hạn"
                            : "Không có công việc sắp đến hạn"}

                    </td>
                </tr>
            `;

            return;
        }

        tbody.innerHTML = issues.map(issue => {

            const priorityColor =
                PRIORITY_COLORS[issue.priority]
                || "secondary";

            const statusColor =
                STATUS_COLORS[issue.statusCategory]
                || "secondary";

            const issueUrl =
                `/kanban.html?projectId=${encodeURIComponent(projectId)}&issueId=${encodeURIComponent(issue.issueId)}`;

            return `

                <tr>

                    <td>

                        <a href="${escapeHtml(issueUrl)}"
                           class="text-decoration-none fw-semibold">

                            ${escapeHtml(issue.issueKey)}

                        </a>

                    </td>

                    <td>
                        ${escapeHtml(issue.title)}
                    </td>

                    <td>
                        ${escapeHtml(
                            issue.assigneeName
                            || "Chưa phân công"
                        )}
                    </td>

                    <td>

                        <span class="badge text-bg-${priorityColor}">

                            ${escapeHtml(
                                PRIORITY_LABELS[issue.priority]
                                || issue.priority
                            )}

                        </span>

                    </td>

                    <td>

                        <span class="badge text-bg-${statusColor}">

                            ${escapeHtml(
                                issue.columnName
                                || STATUS_LABELS[issue.statusCategory]
                                || issue.statusCategory
                            )}

                        </span>

                    </td>

                    <td class="text-nowrap ${overdue ? "text-danger" : ""}">

                        ${escapeHtml(
                            formatDate(issue.dueDate)
                        )}

                    </td>

                    ${overdue ? `
                        <td class="text-danger fw-semibold text-nowrap">
                            ${escapeHtml(issue.overdueDays)} ngày
                        </td>
                    ` : ""}

                </tr>

            `;

        }).join("");
    }

    function setRealtimeStatus(text, color) {

        const element = $("dashboardRealtimeStatus");

        element.className = `badge bg-${color}`;

        element.textContent = text;
    }

    function unsubscribeProject() {

        if (realtimeSubscription) {

            try {

                realtimeSubscription.unsubscribe();

            } catch (_) {
            }

            realtimeSubscription = null;
        }
    }

    function subscribeProject() {

        if (
            !realtimeClient?.connected
            || !projectId
            || !/^[1-9][0-9]*$/.test(projectId)
            || !dashboardData
        ) {
            return;
        }

        const destination =
            `/topic/projects/${projectId}`;

        if (
            realtimeSubscription
            && realtimeSubscription.destination === destination
        ) {
            return;
        }

        unsubscribeProject();

        const subscription = realtimeClient.subscribe(
            destination,
            message => {

                try {

                    const event = JSON.parse(message.body);

                    handleRealtimeEvent(event);

                } catch (error) {

                    console.error(
                        "Dashboard event error:",
                        error
                    );
                }
            }
        );

        realtimeSubscription = {
            destination,

            unsubscribe: () => subscription.unsubscribe()
        };
    }

    function handleRealtimeEvent(event) {

        if (
            String(event.projectId) !== projectId
            || closing
        ) {
            return;
        }

        scheduleRefresh();
    }

    function scheduleRefresh() {

        clearTimeout(refreshTimer);

        if (!projectId || closing) {
            return;
        }

        refreshTimer = setTimeout(() => {

            if (loading) {

                scheduleRefresh();

                return;
            }

            loadDashboard(false);

        }, 400);
    }

    function connectRealtime() {

        if (closing || realtimeClient?.active) {
            return;
        }

        if (typeof StompJs === "undefined") {

            setRealtimeStatus(
                "Không có Real-time",
                "secondary"
            );

            return;
        }

        const protocol =
            window.location.protocol === "https:"
                ? "wss"
                : "ws";

        realtimeClient = new StompJs.Client({

            brokerURL:
                `${protocol}://${window.location.host}/ws`,

            reconnectDelay: 5000,

            connectionTimeout: 10000,

            heartbeatIncoming: 0,

            heartbeatOutgoing: 0,

            connectHeaders: csrf ? {
                [csrf.headerName]: csrf.token
            } : {},

            onConnect: () => {

                realtimeSubscription = null;

                setRealtimeStatus(
                    "Real-time",
                    "success"
                );

                subscribeProject();

                scheduleRefresh();

                console.log(
                    "Dashboard WebSocket connected"
                );
            },

            onWebSocketClose: () => {

                realtimeSubscription = null;

                if (!closing) {

                    setRealtimeStatus(
                        "Đang kết nối lại",
                        "warning"
                    );
                }
            },

            onWebSocketError: error => {

                console.error(
                    "Dashboard WebSocket error:",
                    error
                );

                setRealtimeStatus(
                    "Mất kết nối",
                    "danger"
                );
            },

            onStompError: frame => {

                console.error(
                    "Dashboard STOMP error:",
                    frame.headers.message
                );

                setRealtimeStatus(
                    "Lỗi kết nối",
                    "danger"
                );
            }
        });

        realtimeClient.activate();
    }

    function disconnectRealtime() {

        clearTimeout(refreshTimer);

        unsubscribeProject();

        if (realtimeClient) {

            realtimeClient.deactivate();

            realtimeClient = null;
        }
    }

    function bindEvents() {

        $("dashboardProjectSelect")
            .addEventListener("change", async event => {

                if (loading) {
                    return;
                }

                const selectedId = event.target.value;

                if (!selectedId || selectedId === projectId) {
                    return;
                }

                clearTimeout(refreshTimer);

                unsubscribeProject();

                clearDashboard();

                projectId = selectedId;

                const url = new URL(
                    window.location.href
                );

                url.searchParams.set(
                    "projectId",
                    projectId
                );

                window.history.replaceState(
                    null,
                    "",
                    url
                );

                await loadDashboard(true);
            });

        $("refreshDashboardButton")
            .addEventListener("click", () => {

                loadDashboard(false);
            });

        document.addEventListener(
            "visibilitychange",
            () => {

                if (!document.hidden) {

                    scheduleRefresh();
                }
            }
        );

        window.addEventListener(
            "pagehide",
            () => {

                closing = true;

                disconnectRealtime();
            }
        );

        window.addEventListener(
            "pageshow",
            event => {

                if (event.persisted) {

                    closing = false;

                    loading = false;

                    loadVersion++;

                    connectRealtime();

                    scheduleRefresh();
                }
            }
        );
    }

    document.addEventListener(
        "DOMContentLoaded",
        async () => {

            try {

                csrf = await api("/api/auth/csrf");

                if (!csrf || !csrf.parameterName || !csrf.token) {
                    throw new Error("Không thể lấy mã xác thực đăng xuất. Vui lòng tải lại trang.");
                }

                $("logoutCsrf").name = csrf.parameterName;
                $("logoutCsrf").value = csrf.token;
                $("logoutButton").disabled = false;

                currentUser = await api("/api/auth/me");

                renderCurrentUser();

                bindEvents();

                await loadProjects();

                connectRealtime();

            } catch (error) {

                setVisible(
                    "dashboardLoading",
                    false
                );

                showMessage(error.message);

                updateLoadingState();
            }
        }
    );

})();
