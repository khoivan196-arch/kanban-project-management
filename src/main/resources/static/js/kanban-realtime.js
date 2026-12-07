let realtimeClient = null;

let realtimeSubscription = null;

let realtimeProjectId = null;

let realtimeRefreshTimer = null;

let realtimePending = false;

let realtimeRefreshing = false;

let realtimeDragging = false;

let realtimeClosing = false;

// =========================
// TRẠNG THÁI KẾT NỐI
// =========================

function setRealtimeStatus(
    connected,
    connecting = false
) {

    const status = document.getElementById(
        "realtimeStatus"
    );

    if (!status) return;

    if (connected) {

        status.className =
            "badge text-bg-success";

        status.textContent =
            "● Real-time đang hoạt động";

    } else if (connecting) {

        status.className =
            "badge text-bg-warning";

        status.textContent =
            "● Đang kết nối";

    } else {

        status.className =
            "badge text-bg-secondary";

        status.textContent =
            "● Mất kết nối";
    }
}

// =========================
// KẾT NỐI WEBSOCKET
// =========================

function connectRealtime() {

    if (realtimeClient?.active) return;

    if (typeof StompJs === "undefined") {

        setRealtimeStatus(false);

        console.error(
            "Không tải được thư viện STOMP"
        );

        return;
    }

    realtimeClosing = false;

    setRealtimeStatus(false, true);

    const protocol =

        window.location.protocol === "https:"

            ? "wss:"

            : "ws:";

    const client = new StompJs.Client({

        brokerURL:

            protocol + "//" +

            window.location.host + "/ws",

        reconnectDelay: 5000,

        heartbeatIncoming: 0,

        heartbeatOutgoing: 0,

        connectionTimeout: 10000,

        connectHeaders: csrf

            ? {

                [csrf.headerName]: csrf.token

            }

            : {},

        debug: () => {}
    });

    realtimeClient = client;

    // =========================
    // KẾT NỐI THÀNH CÔNG
    // =========================

    client.onConnect = () => {

        if (realtimeClient !== client

                || realtimeClosing) {

            return;
        }

        realtimeSubscription = null;

        realtimeProjectId = null;

        setRealtimeStatus(true);

        console.log(
            "WebSocket connected"
        );

        if (projectId && board) {

            subscribeRealtimeProject(
                projectId
            );
        }

        if (projectId) {

            scheduleRealtimeRefresh();
        }

        // Đồng bộ bình luận và tài liệu
        // sau khi kết nối lại

        if (
            typeof refreshOpenIssueDetails
                === "function"
        ) {

            refreshOpenIssueDetails();
        }
    };

    // =========================
    // MẤT KẾT NỐI
    // =========================

    client.onWebSocketClose = () => {

        if (realtimeClient !== client) {

            return;
        }

        realtimeSubscription = null;

        realtimeProjectId = null;

        setRealtimeStatus(

            false,

            !realtimeClosing && client.active
        );

        console.log(
            "WebSocket disconnected"
        );
    };

    // =========================
    // LỖI STOMP
    // =========================

    client.onStompError = frame => {

        if (realtimeClient !== client) {

            return;
        }

        setRealtimeStatus(false);

        console.error(

            "STOMP error:",

            frame.headers.message,

            frame.body
        );
    };

    // =========================
    // LỖI WEBSOCKET
    // =========================

    client.onWebSocketError = error => {

        if (realtimeClient !== client) {

            return;
        }

        setRealtimeStatus(false);

        console.error(

            "WebSocket error:",

            error
        );
    };

    client.activate();
}

// =========================
// HỦY ĐĂNG KÝ DỰ ÁN
// =========================

function unsubscribeRealtimeProject() {

    const subscription =
        realtimeSubscription;

    realtimeSubscription = null;

    realtimeProjectId = null;

    if (subscription

            && realtimeClient?.connected) {

        try {

            subscription.unsubscribe();

        } catch (error) {

            console.error(

                "Unsubscribe error:",

                error
            );
        }
    }
}

// =========================
// ĐĂNG KÝ DỰ ÁN
// =========================

function subscribeRealtimeProject(id) {

    const nextId = id

        ? String(id)

        : null;

    if (nextId === realtimeProjectId

            && realtimeSubscription

            && realtimeClient?.connected) {

        return;
    }

    unsubscribeRealtimeProject();

    if (!nextId

            || !realtimeClient?.connected

            || realtimeClosing) {

        return;
    }

    if (!/^[1-9][0-9]*$/.test(nextId)) {

        console.error(

            "Project ID không hợp lệ:",

            nextId
        );

        return;
    }

    const client = realtimeClient;

    try {

        realtimeProjectId = nextId;

        realtimeSubscription =

            client.subscribe(

                "/topic/projects/" + nextId,

                message => {

                    if (realtimeClient !== client

                            || realtimeProjectId !== nextId

                            || realtimeClosing) {

                        return;
                    }

                    try {

                        const event = JSON.parse(

                            message.body
                        );

                        handleRealtimeEvent(
                            event
                        );

                    } catch (error) {

                        console.error(

                            "Realtime message error:",

                            error
                        );
                    }
                }
            );

        console.log(

            "Subscribed project:",

            nextId
        );

    } catch (error) {

        realtimeSubscription = null;

        realtimeProjectId = null;

        console.error(

            "Subscribe error:",

            error
        );
    }
}

// =========================
// NHẬN SỰ KIỆN REALTIME
// =========================

function handleRealtimeEvent(event) {

    if (!event

            || event.projectId == null

            || !projectId

            || realtimeClosing) {

        return;
    }

    // Chỉ nhận sự kiện của dự án hiện tại

    if (String(event.projectId)

            !== String(projectId)) {

        return;
    }

    console.log(

        "Realtime event:",

        event.eventType,

        event
    );

    switch (event.eventType) {

        // =========================
        // CÔNG VIỆC
        // =========================

        case "ISSUE_CREATED":

        case "ISSUE_UPDATED":

        case "ISSUE_MOVED":

        case "ISSUE_DELETED":

        case "ISSUE_ASSIGNED":

            scheduleRealtimeRefresh();

            break;

        // =========================
        // CỘT KANBAN
        // =========================

        case "COLUMN_CREATED":

        case "COLUMN_UPDATED":

        case "COLUMN_DELETED":

            scheduleRealtimeRefresh();

            break;

        // =========================
        // NHÃN CÔNG VIỆC
        // =========================

        case "LABEL_CREATED":

        case "LABEL_UPDATED":

        case "LABEL_DELETED":

        case "ISSUE_LABEL_CHANGED":

            scheduleRealtimeRefresh();

            break;

        // =========================
        // BÌNH LUẬN
        // =========================

        case "COMMENT_CREATED":

        case "COMMENT_UPDATED":

        case "COMMENT_DELETED":

            forwardIssueDetailEvent(event);

            break;

        // =========================
        // TÀI LIỆU ĐÍNH KÈM
        // =========================

        case "ATTACHMENT_CREATED":

        case "ATTACHMENT_DELETED":

            forwardIssueDetailEvent(event);

            break;

        // =========================
        // SỰ KIỆN KHÁC
        // =========================

        default:

            scheduleRealtimeRefresh();

            break;
    }
}

// =========================
// CHUYỂN SỰ KIỆN CHI TIẾT
// =========================

function forwardIssueDetailEvent(event) {

    if (
        typeof handleIssueDetailRealtime
            === "function"
    ) {

        handleIssueDetailRealtime(event);

    } else {

        console.error(

            "Không tìm thấy hàm handleIssueDetailRealtime"
        );
    }

    // Đồng bộ riêng bình luận và tài liệu.
    // Không cần tải lại toàn bộ Kanban Board.
}

// =========================
// LÊN LỊCH CẬP NHẬT BOARD
// =========================

function scheduleRealtimeRefresh(
    delay = 400
) {

    if (realtimeClosing

            || !projectId) {

        return;
    }

    realtimePending = true;

    if (realtimeRefreshTimer !== null) {

        return;
    }

    realtimeRefreshTimer = setTimeout(

        () => {

            realtimeRefreshTimer = null;

            refreshRealtimeBoard();

        },

        delay
    );
}

// =========================
// KIỂM TRA MODAL
// =========================

function isRealtimeModalOpen() {

    return document.querySelector(

        '.modal.show, .modal[aria-modal="true"], .modal[style*="display: block"]'

    ) !== null;
}

// =========================
// KIỂM TRA TRẠNG THÁI
// =========================

function isRealtimeBlocked() {

    return busy

        || boardLoading

        || labelsBusy

        || detailBusy

        || realtimeDragging

        || realtimeRefreshing

        || isRealtimeModalOpen();
}

// =========================
// CẬP NHẬT KANBAN BOARD
// =========================

async function refreshRealtimeBoard() {

    if (realtimeClosing

            || !realtimePending) {

        return;
    }

    if (!projectId) {

        realtimePending = false;

        return;
    }

    // Chờ người dùng hoàn thành thao tác

    if (isRealtimeBlocked()) {

        scheduleRealtimeRefresh(800);

        return;
    }

    realtimePending = false;

    realtimeRefreshing = true;

    const requestedId =
        String(projectId);

    try {

        await loadBoard(requestedId);

        if (String(projectId)

                === requestedId

                && board

                && !realtimeClosing) {

            console.log(

                "Realtime board refresh completed:",

                requestedId
            );
        }

    } catch (error) {

        console.error(

            "Realtime refresh error:",

            error
        );

    } finally {

        realtimeRefreshing = false;

        if (realtimePending

                && !realtimeClosing) {

            scheduleRealtimeRefresh();
        }
    }
}

// =========================
// XỬ LÝ SAU KHI ĐÓNG MODAL
// =========================

document.addEventListener(

    "hidden.bs.modal",

    () => {

        if (realtimeClosing) return;

        if (realtimePending) {

            clearTimeout(
                realtimeRefreshTimer
            );

            realtimeRefreshTimer = null;

            scheduleRealtimeRefresh(100);
        }
    }
);

// =========================
// NGẮT KẾT NỐI WEBSOCKET
// =========================

async function disconnectRealtime() {

    realtimeClosing = true;

    clearTimeout(
        realtimeRefreshTimer
    );

    realtimeRefreshTimer = null;

    realtimePending = false;

    // Dừng lịch cập nhật chi tiết

    if (
        typeof detailRealtimeTimer
            !== "undefined"
    ) {

        clearTimeout(
            detailRealtimeTimer
        );

        detailRealtimeTimer = null;
    }

    if (
        typeof pendingCommentRefresh
            !== "undefined"
    ) {

        pendingCommentRefresh = false;
    }

    if (
        typeof pendingAttachmentRefresh
            !== "undefined"
    ) {

        pendingAttachmentRefresh = false;
    }

    unsubscribeRealtimeProject();

    const client = realtimeClient;

    realtimeClient = null;

    setRealtimeStatus(false);

    if (client) {

        try {

            await client.deactivate();

        } catch (error) {

            console.error(

                "Disconnect error:",

                error
            );
        }
    }
}

// =========================
// RỜI KHỎI TRANG
// =========================

window.addEventListener(

    "pagehide",

    () => {

        disconnectRealtime();
    }
);

// =========================
// QUAY LẠI TRANG
// =========================

window.addEventListener(

    "pageshow",

    event => {

        if (event.persisted

                && currentUser) {

            connectRealtime();
        }
    }
);