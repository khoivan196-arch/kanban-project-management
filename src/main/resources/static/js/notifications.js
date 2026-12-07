(() => {

    "use strict";

    let notifications = [];

    let unreadCount = 0;

    let unreadOnly = false;

    let notificationCsrf = null;

    let notificationUser = null;

    let notificationClient = null;

    let notificationSubscription = null;

    let notificationBusy = false;

    let refreshTimer = null;

    let refreshVersion = 0;

    let notificationClosing = false;

    const element = id =>
        document.getElementById(id);

    // =========================
    // GỌI API
    // =========================

    async function notificationApi(
        url,
        method = "GET"
    ) {

        const headers = {
            "Accept": "application/json"
        };

        if (method !== "GET" && notificationCsrf) {

            headers[notificationCsrf.headerName] =
                notificationCsrf.token;
        }

        const response = await fetch(url, {

            method: method,

            headers: headers,

            credentials: "same-origin",

            cache: "no-store"
        });

        if (response.status === 401
                || response.redirected) {

            window.location.href = "/login.html";

            throw new Error(
                "Phiên đăng nhập đã hết hạn"
            );
        }

        if (!response.ok) {

            let message =
                "Không thể thực hiện yêu cầu";

            try {

                const data = await response.json();

                message = data.message
                    || data.detail
                    || message;

            } catch (error) {
                console.error(error);
            }

            throw new Error(message);
        }

        if (response.status === 204) {

            return null;
        }

        return response.json();
    }

    // =========================
    // CHỐNG XSS
    // =========================

    function escapeNotification(value) {

        return String(value ?? "")

            .replace(/&/g, "&amp;")

            .replace(/</g, "&lt;")

            .replace(/>/g, "&gt;")

            .replace(/"/g, "&quot;")

            .replace(/'/g, "&#39;");
    }

    // =========================
    // HIỂN THỊ LỖI
    // =========================

    function showNotificationMessage(
        message,
        type = "danger"
    ) {

        const target =
            element("notificationMessage")
            || element("notificationDropdownMessage");

        if (!target) {

            console.error(message);

            return;
        }

        target.className =
            "alert alert-" + type + " py-2 mb-2";

        target.textContent = message;
    }

    function clearNotificationMessage() {

        [
            "notificationMessage",
            "notificationDropdownMessage"

        ].forEach(id => {

            const target = element(id);

            if (target) {

                target.classList.add("d-none");

                target.textContent = "";
            }
        });
    }

    // =========================
    // LOẠI THÔNG BÁO
    // =========================

    function getNotificationType(type) {

        const types = {

            ISSUE_CREATED: {
                title: "Công việc mới",
                icon: "bi-plus-circle",
                color: "primary"
            },

            ISSUE_ASSIGNED: {
                title: "Giao công việc",
                icon: "bi-person-check",
                color: "primary"
            },

            ISSUE_UPDATED: {
                title: "Cập nhật công việc",
                icon: "bi-pencil-square",
                color: "info"
            },

            ISSUE_MOVED: {
                title: "Thay đổi trạng thái",
                icon: "bi-arrow-left-right",
                color: "success"
            },

            ISSUE_DELETED: {
                title: "Xóa công việc",
                icon: "bi-trash",
                color: "danger"
            },

            COMMENT_CREATED: {
                title: "Bình luận mới",
                icon: "bi-chat-dots",
                color: "primary"
            },

            ATTACHMENT_CREATED: {
                title: "Tài liệu mới",
                icon: "bi-paperclip",
                color: "warning"
            },

            PROJECT_MEMBER_ADDED: {
                title: "Thành viên dự án",
                icon: "bi-person-plus",
                color: "success"
            },

            PROJECT_ROLE_CHANGED: {
                title: "Thay đổi vai trò",
                icon: "bi-shield-check",
                color: "info"
            }
        };

        return types[type] || {

            title: "Thông báo",

            icon: "bi-bell",

            color: "secondary"
        };
    }

    // =========================
    // ĐỊNH DẠNG THỜI GIAN
    // =========================

    function formatNotificationDate(value) {

        if (!value) {

            return "";
        }

        const date = new Date(value);

        if (Number.isNaN(date.getTime())) {

            return "";
        }

        return date.toLocaleString("vi-VN", {

            hour: "2-digit",

            minute: "2-digit",

            day: "2-digit",

            month: "2-digit",

            year: "numeric"
        });
    }

    // =========================
    // KIỂM TRA ĐÃ ĐỌC
    // =========================

    function isNotificationRead(notification) {

        return notification.read === true

            || notification.isRead === true;
    }

    // =========================
    // CẬP NHẬT CHUÔNG
    // =========================

    function renderNotificationCount() {

        const badge =
            element("notificationBadge");

        if (badge) {

            badge.textContent = unreadCount > 99

                ? "99+"

                : String(unreadCount);

            badge.classList.toggle(
                "d-none",
                unreadCount === 0
            );
        }

        const total =
            element("notificationTotal");

        const unread =
            element("notificationUnread");

        const read =
            element("notificationRead");

        if (total) {

            total.textContent =
                notifications.length;
        }

        if (unread) {

            unread.textContent =
                unreadCount;
        }

        if (read) {

            read.textContent =
                notifications.filter(
                    isNotificationRead
                ).length;
        }

        const allButton =
            element("notificationAllButton");

        const unreadButton =
            element("notificationUnreadButton");

        if (allButton) {

            allButton.textContent =
                `Tất cả (${notifications.length})`;
        }

        if (unreadButton) {

            unreadButton.textContent =
                `Chưa đọc (${unreadCount})`;
        }

        updateNotificationButtons();
    }

    // =========================
    // HIỂN THỊ DROPDOWN
    // =========================

    function renderNotificationDropdown() {

        const list =
            element("notificationDropdownList");

        if (!list) {

            return;
        }

        const items =
            notifications.slice(0, 5);

        if (items.length === 0) {

            list.innerHTML = `

                <div class="text-center text-muted p-4">

                    <i class="bi bi-bell-slash fs-2"></i>

                    <p class="mb-0 mt-2">
                        Không có thông báo
                    </p>

                </div>
            `;

            return;
        }

        list.innerHTML = items.map(item => {

            const type =
                getNotificationType(item.type);

            const read =
                isNotificationRead(item);

            return `

                <button
                    type="button"
                    class="list-group-item
                           list-group-item-action
                           text-wrap
                           ${read ? "" : "bg-primary-subtle"}"
                    data-notification-open="${escapeNotification(item.notificationId)}">

                    <div class="d-flex gap-3">

                        <div class="text-${type.color} fs-5">

                            <i class="bi ${type.icon}"></i>

                        </div>

                        <div class="flex-grow-1 text-break">

                            <div class="fw-semibold">

                                ${type.title}

                            </div>

                            <div class="small">

                                ${escapeNotification(item.content)}

                            </div>

                            <small class="text-muted">

                                ${formatNotificationDate(item.createdAt)}

                            </small>

                        </div>

                        ${read ? "" : `
                            <span class="text-primary">
                                <i class="bi bi-circle-fill small"></i>
                            </span>
                        `}

                    </div>

                </button>
            `;

        }).join("");

        updateNotificationButtons();
    }

    // =========================
    // HIỂN THỊ DANH SÁCH
    // =========================

    function renderNotificationList() {

        const list =
            element("notificationList");

        if (!list) {

            return;
        }

        const items = unreadOnly

            ? notifications.filter(
                item => !isNotificationRead(item)
            )

            : notifications;

        if (items.length === 0) {

            list.innerHTML = `

                <div class="text-center text-muted py-5">

                    <i class="bi bi-bell-slash display-5"></i>

                    <h5 class="mt-3">

                        Không có thông báo

                    </h5>

                    <p class="mb-0">

                        Các hoạt động mới sẽ xuất hiện tại đây.

                    </p>

                </div>
            `;

            return;
        }

        list.innerHTML = items.map(item => {

            const type =
                getNotificationType(item.type);

            const read =
                isNotificationRead(item);

            const id =
                escapeNotification(item.notificationId);

            return `

                <div class="list-group-item p-3
                    ${read ? "" : "bg-primary-subtle"}">

                    <div class="d-flex gap-3 align-items-start">

                        <div class="rounded-circle
                                    bg-${type.color}-subtle
                                    text-${type.color}
                                    p-3">

                            <i class="bi ${type.icon} fs-5"></i>

                        </div>

                        <div class="flex-grow-1 text-break">

                            <div class="d-flex flex-wrap gap-2">

                                <h6 class="mb-1">

                                    ${type.title}

                                </h6>

                                ${read ? "" : `
                                    <span class="badge text-bg-primary">
                                        Chưa đọc
                                    </span>
                                `}

                            </div>

                            <p class="mb-2">

                                ${escapeNotification(item.content)}

                            </p>

                            ${item.projectName ? `

                                <span class="badge text-bg-secondary">

                                    ${escapeNotification(item.projectName)}

                                </span>

                            ` : ""}

                            ${item.issueKey ? `

                                <span class="badge text-bg-light border">

                                    ${escapeNotification(item.issueKey)}

                                </span>

                            ` : ""}

                            <div class="small text-muted mt-2">

                                <i class="bi bi-clock"></i>

                                ${formatNotificationDate(item.createdAt)}

                            </div>

                            <div class="d-flex flex-wrap gap-2 mt-3">

                                ${item.issueId && item.projectId ? `

                                    <button
                                        class="btn btn-sm btn-outline-primary"
                                        data-notification-open="${id}">

                                        <i class="bi bi-box-arrow-up-right"></i>

                                        Mở công việc

                                    </button>

                                ` : ""}

                                ${read ? "" : `

                                    <button
                                        class="btn btn-sm btn-outline-success"
                                        data-notification-read="${id}">

                                        <i class="bi bi-check2"></i>

                                        Đánh dấu đã đọc

                                    </button>

                                `}

                            </div>

                        </div>

                        <button
                            class="btn btn-sm btn-outline-danger"
                            title="Xóa thông báo"
                            data-notification-delete="${id}">

                            <i class="bi bi-trash"></i>

                        </button>

                    </div>

                </div>
            `;

        }).join("");

        updateNotificationButtons();
    }

    // =========================
    // TẢI DỮ LIỆU
    // =========================

    async function loadNotifications() {

        const version = ++refreshVersion;

        try {

            const data = await notificationApi(
                "/api/notifications"
            );

            if (version !== refreshVersion
                    || notificationClosing) {

                return;
            }

            notifications = Array.isArray(data)

                ? data

                : [];

            unreadCount = notifications.filter(

                item => !isNotificationRead(item)

            ).length;

            renderNotificationCount();

            renderNotificationDropdown();

            renderNotificationList();

        } catch (error) {

            if (version === refreshVersion) {

                showNotificationMessage(
                    error.message
                );
            }
        }
    }

    // =========================
    // KHÓA NÚT KHI ĐANG XỬ LÝ
    // =========================

    function updateNotificationButtons() {

        document.querySelectorAll(

            "[data-notification-open], " +

            "[data-notification-read], " +

            "[data-notification-delete]"

        ).forEach(button => {

            button.disabled = notificationBusy;
        });

        [

            "notificationMarkAll",

            "notificationDropdownMarkAll"

        ].forEach(id => {

            const button = element(id);

            if (button) {

                button.disabled =
                    notificationBusy
                    || unreadCount === 0;
            }
        });
    }

    function setNotificationBusy(value) {

        notificationBusy = value;

        updateNotificationButtons();
    }

    // =========================
    // ĐÁNH DẤU ĐÃ ĐỌC
    // =========================

    async function markNotificationRead(id) {

        if (notificationBusy) {

            return;
        }

        setNotificationBusy(true);

        clearNotificationMessage();

        try {

            await notificationApi(

                `/api/notifications/${encodeURIComponent(id)}/read`,

                "PATCH"
            );

            await loadNotifications();

        } catch (error) {

            showNotificationMessage(error.message);

        } finally {

            setNotificationBusy(false);
        }
    }

    // =========================
    // ĐỌC TẤT CẢ
    // =========================

    async function markAllNotificationsRead() {

        if (notificationBusy) {

            return;
        }

        setNotificationBusy(true);

        clearNotificationMessage();

        try {

            await notificationApi(

                "/api/notifications/read-all",

                "PATCH"
            );

            await loadNotifications();

        } catch (error) {

            showNotificationMessage(error.message);

        } finally {

            setNotificationBusy(false);
        }
    }

    // =========================
    // XÓA THÔNG BÁO
    // =========================

    async function deleteNotification(id) {

        if (notificationBusy) {

            return;
        }

        if (!window.confirm(
                "Bạn có chắc muốn xóa thông báo này?"
            )) {

            return;
        }

        setNotificationBusy(true);

        clearNotificationMessage();

        try {

            await notificationApi(

                `/api/notifications/${encodeURIComponent(id)}`,

                "DELETE"
            );

            await loadNotifications();

        } catch (error) {

            showNotificationMessage(error.message);

        } finally {

            setNotificationBusy(false);
        }
    }

    // =========================
    // MỞ CÔNG VIỆC
    // =========================

    async function openNotification(id) {

        if (notificationBusy) {

            return;
        }

        const notification = notifications.find(

            item => String(item.notificationId)
                === String(id)
        );

        if (!notification) {

            return;
        }

        setNotificationBusy(true);

        clearNotificationMessage();

        try {

            let latest = notification;

            if (!isNotificationRead(notification)) {

                latest = await notificationApi(

                    `/api/notifications/${encodeURIComponent(id)}/read`,

                    "PATCH"
                );

            } else {

                const data = await notificationApi(
                    "/api/notifications"
                );

                latest = data.find(

                    item => String(item.notificationId)
                        === String(id)
                );
            }

            if (latest?.projectId && latest?.issueId) {

                const params = new URLSearchParams({

                    projectId: latest.projectId,

                    issueId: latest.issueId
                });

                window.location.href =
                    "/kanban.html?" + params.toString();

                return;
            }

            await loadNotifications();

        } catch (error) {

            showNotificationMessage(error.message);

        } finally {

            setNotificationBusy(false);
        }
    }

    // =========================
    // LỌC THÔNG BÁO
    // =========================

    function setNotificationFilter(value) {

        unreadOnly = value;

        const allButton =
            element("notificationAllButton");

        const unreadButton =
            element("notificationUnreadButton");

        if (allButton) {

            allButton.className = unreadOnly

                ? "btn btn-outline-primary"

                : "btn btn-primary";
        }

        if (unreadButton) {

            unreadButton.className = unreadOnly

                ? "btn btn-primary"

                : "btn btn-outline-primary";
        }

        renderNotificationList();
    }

    // =========================
    // REALTIME REFRESH
    // =========================

    function scheduleNotificationRefresh() {

        if (notificationClosing) {

            return;
        }

        clearTimeout(refreshTimer);

        refreshTimer = setTimeout(() => {

            refreshTimer = null;

            if (notificationBusy) {

                scheduleNotificationRefresh();

                return;
            }

            loadNotifications();

        }, 300);
    }

    // =========================
    // KẾT NỐI WEBSOCKET
    // =========================

    function connectNotificationRealtime() {

        if (notificationClient?.active) {

            return;
        }

        if (typeof StompJs === "undefined") {

            console.error(
                "Không tìm thấy thư viện STOMP"
            );

            return;
        }

        notificationClosing = false;

        const protocol =
            window.location.protocol === "https:"

                ? "wss:"

                : "ws:";

        const client = new StompJs.Client({

            brokerURL:

                protocol + "//"

                + window.location.host

                + "/ws",

            reconnectDelay: 5000,

            connectionTimeout: 10000,

            heartbeatIncoming: 0,

            heartbeatOutgoing: 0,

            connectHeaders: notificationCsrf

                ? {

                    [notificationCsrf.headerName]:

                        notificationCsrf.token

                }

                : {},

            debug: () => {}
        });

        notificationClient = client;

        client.onConnect = () => {

            if (notificationClosing
                    || notificationClient !== client) {

                return;
            }

            notificationSubscription = client.subscribe(

                "/user/queue/notifications",

                message => {

                    try {

                        const event =
                            JSON.parse(message.body);

                        if (String(event.userId)
                                !== String(notificationUser.userId)) {

                            return;
                        }

                        console.log(
                            "Notification realtime:",
                            event.eventType
                        );

                        scheduleNotificationRefresh();

                    } catch (error) {

                        console.error(error);
                    }
                }
            );

            console.log(
                "Notification WebSocket connected"
            );

            scheduleNotificationRefresh();
        };

        client.onWebSocketClose = () => {

            if (notificationClient === client) {

                notificationSubscription = null;
            }
        };

        client.onStompError = frame => {

            console.error(
                "Notification STOMP error:",
                frame.headers.message
            );
        };

        client.onWebSocketError = error => {

            console.error(
                "Notification WebSocket error:",
                error
            );
        };

        client.activate();
    }

    // =========================
    // NGẮT WEBSOCKET
    // =========================

    async function disconnectNotificationRealtime() {

        notificationClosing = true;

        refreshVersion++;

        clearTimeout(refreshTimer);

        refreshTimer = null;

        if (notificationSubscription
                && notificationClient?.connected) {

            try {

                notificationSubscription.unsubscribe();

            } catch (error) {

                console.error(error);
            }
        }

        notificationSubscription = null;

        const client = notificationClient;

        notificationClient = null;

        if (client) {

            try {

                await client.deactivate();

            } catch (error) {

                console.error(error);
            }
        }
    }

    // =========================
    // ĐĂNG XUẤT
    // =========================

    async function logoutNotificationPage() {

        try {

            const csrf = await notificationApi(
                "/api/auth/csrf"
            );

            const response = await fetch("/logout", {

                method: "POST",

                credentials: "same-origin",

                headers: {

                    [csrf.headerName]: csrf.token
                }
            });

            if (!response.ok) {

                throw new Error(
                    "Không thể đăng xuất"
                );
            }

            window.location.href =
                "/login.html?logout";

        } catch (error) {

            showNotificationMessage(error.message);
        }
    }

    // =========================
    // GẮN SỰ KIỆN
    // =========================

    function bindNotificationEvents() {

        element("notificationMarkAll")

            ?.addEventListener(
                "click",
                markAllNotificationsRead
            );

        element("notificationDropdownMarkAll")

            ?.addEventListener(
                "click",
                markAllNotificationsRead
            );

        element("notificationAllButton")

            ?.addEventListener(
                "click",
                () => setNotificationFilter(false)
            );

        element("notificationUnreadButton")

            ?.addEventListener(
                "click",
                () => setNotificationFilter(true)
            );

        element("notificationRefreshButton")

            ?.addEventListener(
                "click",
                loadNotifications
            );

        element("notificationBell")

            ?.addEventListener(
                "show.bs.dropdown",
                loadNotifications
            );

        element("notificationLogoutButton")

            ?.addEventListener(
                "click",
                logoutNotificationPage
            );

        document.addEventListener("click", event => {

            const openButton = event.target.closest(
                "[data-notification-open]"
            );

            const readButton = event.target.closest(
                "[data-notification-read]"
            );

            const deleteButton = event.target.closest(
                "[data-notification-delete]"
            );

            if (openButton) {

                openNotification(
                    openButton.dataset.notificationOpen
                );

            } else if (readButton) {

                markNotificationRead(
                    readButton.dataset.notificationRead
                );

            } else if (deleteButton) {

                deleteNotification(
                    deleteButton.dataset.notificationDelete
                );
            }
        });
    }

    // =========================
    // THÔNG TIN NGƯỜI DÙNG
    // =========================

    function renderNotificationUser() {

        const name =
            element("notificationUserName");

        const role =
            element("notificationUserRole");

        if (name) {

            name.textContent =
                notificationUser.fullName;
        }

        if (role) {

            role.textContent =

                notificationUser.systemRole === "ADMIN"

                    ? "Administrator"

                    : notificationUser.jobPosition;
        }

        const admin =
            notificationUser.systemRole === "ADMIN";

        const client =
            notificationUser.jobPosition === "CLIENT";

        document.querySelectorAll(
            "[data-notification-admin]"
        ).forEach(item => {

            item.classList.toggle(
                "d-none",
                !admin
            );
        });

        document.querySelectorAll(
            "[data-notification-staff]"
        ).forEach(item => {

            item.classList.toggle(
                "d-none",
                client
            );
        });

        document.querySelectorAll(
            "[data-notification-member]"
        ).forEach(item => {

            item.classList.toggle(
                "d-none",
                admin || client
            );
        });
    }

    // =========================
    // KHỞI TẠO
    // =========================

    document.addEventListener(
        "DOMContentLoaded",
        async () => {

            if (!element("notificationBell")
                    && !element("notificationList")) {

                return;
            }

            try {

                notificationUser =
                    await notificationApi(
                        "/api/auth/me"
                    );

                notificationCsrf =
                    await notificationApi(
                        "/api/auth/csrf"
                    );

                renderNotificationUser();

                bindNotificationEvents();

                await loadNotifications();

                connectNotificationRealtime();

            } catch (error) {

                showNotificationMessage(error.message);
            }
        }
    );

    window.addEventListener(
        "pagehide",
        disconnectNotificationRealtime
    );

    window.addEventListener(
        "pageshow",
        event => {

            if (event.persisted && notificationUser) {

                notificationClosing = false;

                loadNotifications();

                connectNotificationRealtime();
            }
        }
    );

    document.addEventListener(
        "visibilitychange",
        () => {

            if (!document.hidden && notificationUser) {

                scheduleNotificationRefresh();
            }
        }
    );

})();