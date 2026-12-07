let detailProjectId = null;
let detailIssueId = null;

let detailComments = [];
let detailAttachments = [];

let detailBusy = false;
let detailVersion = 0;

let commentLoadVersion = 0;
let attachmentLoadVersion = 0;

let detailRealtimeTimer = null;
let detailRealtimeRefreshing = false;

let pendingCommentRefresh = false;
let pendingAttachmentRefresh = false;

// =========================
// KHỞI TẠO
// =========================

document.addEventListener("DOMContentLoaded", () => {

    $("sendCommentButton").addEventListener(
        "click",
        sendComment
    );

    $("uploadAttachmentButton").addEventListener(
        "click",
        uploadAttachment
    );

    $("commentList").addEventListener(
        "click",
        handleCommentAction
    );

    $("attachmentList").addEventListener(
        "click",
        handleAttachmentAction
    );

    $("issueModal").addEventListener(
        "hide.bs.modal",
        event => {

            if (detailBusy) {

                event.preventDefault();
            }
        }
    );

    $("issueModal").addEventListener(
        "hidden.bs.modal",
        hideIssueDetails
    );
});

// =========================
// KIỂM TRA PHÂN QUYỀN
// =========================

function canWriteDetails() {

    return [

        "ADMIN",
        "OWNER_PM",
        "TEAM_LEAD",
        "MEMBER"

    ].includes(currentRole());
}

function canPerformDetailAction() {

    return detailIssueId

        && detailProjectId

        && !detailBusy

        && !busy

        && !labelsBusy

        && !boardLoading

        && !realtimeDragging

        && canWriteDetails();
}

// =========================
// ĐƯỜNG DẪN API
// =========================

function detailBaseUrl() {

    return `/api/projects/${detailProjectId}/issues/${detailIssueId}`;
}

// =========================
// HIỂN THỊ THÔNG BÁO
// =========================

function showDetailMessage(
    message,
    type = "success"
) {

    $("detailMessage").className =
        `alert alert-${type}`;

    $("detailMessage").textContent =
        message;
}

// =========================
// ĐỊNH DẠNG NGÀY GIỜ
// =========================

function formatDetailDate(value) {

    if (!value) return "";

    const date = new Date(value);

    if (Number.isNaN(date.getTime())) {

        return "";
    }

    return date.toLocaleString("vi-VN");
}

// =========================
// ĐỊNH DẠNG DUNG LƯỢNG
// =========================

function formatFileSize(size) {

    const bytes = Number(size || 0);

    if (bytes < 1024) {

        return bytes + " B";
    }

    if (bytes < 1024 * 1024) {

        return (bytes / 1024).toFixed(1)
            + " KB";
    }

    return (

        bytes / (1024 * 1024)

    ).toFixed(2) + " MB";
}

// =========================
// ẨN CHI TIẾT CÔNG VIỆC
// =========================

function hideIssueDetails() {

    detailVersion++;

    commentLoadVersion++;

    attachmentLoadVersion++;

    clearTimeout(detailRealtimeTimer);

    detailRealtimeTimer = null;

    pendingCommentRefresh = false;

    pendingAttachmentRefresh = false;

    detailProjectId = null;

    detailIssueId = null;

    detailComments = [];

    detailAttachments = [];

    $("issueDetailsPanel")
        .classList.add("d-none");

    $("commentList").innerHTML = "";

    $("attachmentList").innerHTML = "";

    $("commentContent").value = "";

    $("attachmentFile").value = "";

    $("commentCount").textContent = "0";

    $("attachmentCount").textContent = "0";

    $("detailMessage")
        .classList.add("d-none");
}

// =========================
// HIỂN THỊ CHI TIẾT
// =========================

async function showIssueDetails(issue) {

    hideIssueDetails();

    if (!issue || !projectId) return;

    detailProjectId = String(projectId);

    detailIssueId = String(issue.issueId);

    $("issueDetailsPanel")
        .classList.remove("d-none");

    $("detailReporter").textContent =

        issue.reporterName ||
        "Không xác định";

    $("detailCreatedAt").textContent =

        formatDetailDate(issue.createdAt);

    const column = board?.columns.find(item =>

        String(item.columnId) ===

        String(issue.columnId)
    );

    $("detailStatus").textContent =

        column?.name || "";

    $("commentInputSection")
        .classList.toggle(

            "d-none",

            !canWriteDetails()
        );

    $("attachmentUploadSection")
        .classList.toggle(

            "d-none",

            !canWriteDetails()
        );

    await loadIssueDetails();
}

// =========================
// TẢI CHI TIẾT CÔNG VIỆC
// =========================

async function loadIssueDetails() {

    if (!detailIssueId
            || !detailProjectId) {

        return;
    }

    const version = detailVersion;

    $("commentList").innerHTML = `

        <div class="text-secondary small py-2">

            Đang tải bình luận...

        </div>
    `;

    $("attachmentList").innerHTML = `

        <div class="text-secondary small py-2">

            Đang tải tài liệu...

        </div>
    `;

    const results = await Promise.allSettled([

        loadComments(),

        loadAttachments()
    ]);

    if (version !== detailVersion) {

        return;
    }

    if (results[0].status === "rejected") {

        $("commentList").textContent =

            "Không thể tải bình luận";
    }

    if (results[1].status === "rejected") {

        $("attachmentList").textContent =

            "Không thể tải tài liệu";
    }
}

// =========================
// TẢI DANH SÁCH BÌNH LUẬN
// =========================

async function loadComments() {

    if (!detailIssueId
            || !detailProjectId) {

        return;
    }

    const version = detailVersion;

    const requestVersion =
        ++commentLoadVersion;

    const baseUrl = detailBaseUrl();

    const result = await api(

        `${baseUrl}/comments`
    );

    if (version !== detailVersion

            || requestVersion !== commentLoadVersion) {

        return;
    }

    detailComments = Array.isArray(result)

        ? result

        : [];

    renderComments();
}

// =========================
// TẢI DANH SÁCH TÀI LIỆU
// =========================

async function loadAttachments() {

    if (!detailIssueId
            || !detailProjectId) {

        return;
    }

    const version = detailVersion;

    const requestVersion =
        ++attachmentLoadVersion;

    const baseUrl = detailBaseUrl();

    const result = await api(

        `${baseUrl}/attachments`
    );

    if (version !== detailVersion

            || requestVersion !== attachmentLoadVersion) {

        return;
    }

    detailAttachments = Array.isArray(result)

        ? result

        : [];

    renderAttachments();
}

// =========================
// NHẬN SỰ KIỆN REALTIME
// =========================

function handleIssueDetailRealtime(event) {

    if (!event

            || !detailProjectId

            || !detailIssueId) {

        return;
    }

    if (String(event.projectId)

            !== String(detailProjectId)) {

        return;
    }

    if (String(event.issueId)

            !== String(detailIssueId)) {

        return;
    }

    switch (event.eventType) {

        case "COMMENT_CREATED":

        case "COMMENT_UPDATED":

        case "COMMENT_DELETED":

            pendingCommentRefresh = true;

            break;

        case "ATTACHMENT_CREATED":

        case "ATTACHMENT_DELETED":

            pendingAttachmentRefresh = true;

            break;

        default:

            return;
    }

    scheduleIssueDetailRefresh();
}

// =========================
// LÊN LỊCH ĐỒNG BỘ REALTIME
// =========================

function scheduleIssueDetailRefresh(delay = 300) {

    if (!detailIssueId
            || !detailProjectId) {

        return;
    }

    if (!pendingCommentRefresh

            && !pendingAttachmentRefresh) {

        return;
    }

    if (detailRealtimeTimer !== null) {

        return;
    }

    detailRealtimeTimer = setTimeout(() => {

        detailRealtimeTimer = null;

        refreshIssueDetailsRealtime();

    }, delay);
}

// =========================
// KIỂM TRA TRẠNG THÁI
// =========================

function isDetailRealtimeBlocked() {

    return detailBusy

        || busy

        || labelsBusy

        || boardLoading

        || realtimeDragging

        || detailRealtimeRefreshing;
}

// =========================
// ĐỒNG BỘ CHI TIẾT REALTIME
// =========================

async function refreshIssueDetailsRealtime() {

    if (!detailIssueId
            || !detailProjectId) {

        pendingCommentRefresh = false;

        pendingAttachmentRefresh = false;

        return;
    }

    if (!pendingCommentRefresh

            && !pendingAttachmentRefresh) {

        return;
    }

    if (isDetailRealtimeBlocked()) {

        scheduleIssueDetailRefresh(600);

        return;
    }

    const version = detailVersion;

    const refreshComments =
        pendingCommentRefresh;

    const refreshAttachments =
        pendingAttachmentRefresh;

    pendingCommentRefresh = false;

    pendingAttachmentRefresh = false;

    detailRealtimeRefreshing = true;

    try {

        const requests = [];

        if (refreshComments) {

            requests.push(loadComments());
        }

        if (refreshAttachments) {

            requests.push(loadAttachments());
        }

        const results =
            await Promise.allSettled(requests);

        if (version !== detailVersion) {

            return;
        }

        results.forEach(result => {

            if (result.status === "rejected") {

                console.error(

                    "Realtime detail error:",

                    result.reason
                );
            }
        });

        console.log(

            "Realtime issue details refreshed:",

            detailIssueId
        );

    } finally {

        detailRealtimeRefreshing = false;

        if (pendingCommentRefresh

                || pendingAttachmentRefresh) {

            scheduleIssueDetailRefresh();
        }
    }
}

// =========================
// ĐỒNG BỘ SAU KHI RECONNECT
// =========================

function refreshOpenIssueDetails() {

    if (!detailIssueId
            || !detailProjectId) {

        return;
    }

    pendingCommentRefresh = true;

    pendingAttachmentRefresh = true;

    scheduleIssueDetailRefresh();
}

// =========================
// HIỂN THỊ BÌNH LUẬN
// =========================

function renderComments() {

    $("commentCount").textContent =

        detailComments.length;

    if (!detailComments.length) {

        $("commentList").innerHTML = `

            <div class="text-secondary text-center
                        border rounded py-4">

                <i class="bi bi-chat fs-3"></i>

                <div class="mt-2">

                    Chưa có bình luận nào

                </div>

            </div>
        `;

        return;
    }

    $("commentList").innerHTML =

        detailComments.map(comment => `

            <div class="border rounded p-3">

                <div class="d-flex align-items-start gap-3">

                    <i class="bi bi-person-circle
                              text-primary fs-3"></i>

                    <div class="flex-grow-1">

                        <div class="fw-semibold">

                            ${escapeHtml(comment.fullName)}

                        </div>

                        <small class="text-secondary">

                            ${formatDetailDate(
                                comment.createdAt
                            )}

                            ${comment.updatedAt

                                && comment.updatedAt !== comment.createdAt

                                ? " · Đã chỉnh sửa"

                                : ""}

                        </small>

                        <div class="mt-2 text-break">

                            ${escapeHtml(comment.content)

                                .replace(/\r?\n/g, "<br>")}

                        </div>

                        <div class="d-flex gap-3 mt-2">

                            ${comment.canEdit
                                && canWriteDetails() ? `

                                <button type="button"

                                        class="btn btn-link btn-sm
                                               p-0 text-decoration-none"

                                        data-edit-comment="${escapeHtml(comment.commentId)}"

                                        ${detailBusy ? "disabled" : ""}>

                                    Chỉnh sửa

                                </button>

                            ` : ""}

                            ${comment.canDelete
                                && canWriteDetails() ? `

                                <button type="button"

                                        class="btn btn-link btn-sm
                                               text-danger p-0
                                               text-decoration-none"

                                        data-delete-comment="${escapeHtml(comment.commentId)}"

                                        ${detailBusy ? "disabled" : ""}>

                                    Xóa

                                </button>

                            ` : ""}

                        </div>

                    </div>

                </div>

            </div>

        `).join("");
}

// =========================
// ICON TÀI LIỆU
// =========================

function getFileIcon(fileName) {

    const extension = String(fileName)

        .split(".")

        .pop()

        .toLowerCase();

    const icons = {

        pdf: "file-earmark-pdf",

        doc: "file-earmark-word",

        docx: "file-earmark-word",

        xls: "file-earmark-excel",

        xlsx: "file-earmark-excel",

        ppt: "file-earmark-ppt",

        pptx: "file-earmark-ppt",

        png: "file-earmark-image",

        jpg: "file-earmark-image",

        jpeg: "file-earmark-image",

        zip: "file-earmark-zip",

        csv: "file-earmark-spreadsheet",

        txt: "file-earmark-text"
    };

    return icons[extension] ||

        "file-earmark-text";
}

// =========================
// HIỂN THỊ TÀI LIỆU
// =========================

function renderAttachments() {

    $("attachmentCount").textContent =

        detailAttachments.length;

    if (!detailAttachments.length) {

        $("attachmentList").innerHTML = `

            <div class="border rounded
                        text-center text-secondary py-4">

                <i class="bi bi-paperclip fs-3"></i>

                <div class="mt-2">

                    Chưa có tài liệu đính kèm

                </div>

            </div>
        `;

        return;
    }

    $("attachmentList").innerHTML =

        detailAttachments.map(attachment => {

            const icon = getFileIcon(

                attachment.fileName
            );

            const downloadUrl =

                `${detailBaseUrl()}/attachments/` +

                `${encodeURIComponent(attachment.attachmentId)}/download`;

            return `

                <div class="border rounded p-3">

                    <div class="d-flex align-items-center gap-3">

                        <i class="bi bi-${icon}
                                  fs-2 text-primary"></i>

                        <div class="flex-grow-1">

                            <div class="fw-semibold text-break">

                                ${escapeHtml(attachment.fileName)}

                            </div>

                            <small class="text-secondary">

                                ${formatFileSize(attachment.fileSize)}

                                ·

                                ${escapeHtml(attachment.fullName)}

                            </small>

                            <div class="small text-secondary">

                                ${formatDetailDate(
                                    attachment.createdAt
                                )}

                            </div>

                        </div>

                        <a href="${escapeHtml(downloadUrl)}"

                           class="btn btn-outline-primary btn-sm"

                           title="Tải xuống">

                            <i class="bi bi-download"></i>

                        </a>

                        ${attachment.canDelete
                            && canWriteDetails() ? `

                            <button type="button"

                                    class="btn btn-outline-danger btn-sm"

                                    data-delete-attachment="${escapeHtml(attachment.attachmentId)}"

                                    title="Xóa tài liệu"

                                    ${detailBusy ? "disabled" : ""}>

                                <i class="bi bi-trash"></i>

                            </button>

                        ` : ""}

                    </div>

                </div>
            `;

        }).join("");
}

// =========================
// KHÓA THAO TÁC
// =========================

function setDetailBusy(value) {

    detailBusy = value;

    const locked = value

        || busy

        || labelsBusy

        || boardLoading

        || realtimeDragging;

    $("sendCommentButton").disabled =

        locked || !canWriteDetails();

    $("uploadAttachmentButton").disabled =

        locked || !canWriteDetails();

    $("commentContent").disabled =

        locked || !canWriteDetails();

    $("attachmentFile").disabled =

        locked || !canWriteDetails();

    $("saveButton").disabled = locked;

    $("deleteButton").disabled = locked;

    document.querySelectorAll(

        "#commentList button, #attachmentList button"

    ).forEach(button => {

        button.disabled = locked;
    });

    if (typeof updateInteractionState === "function") {

        updateInteractionState();

    } else {

        $("projectSelect").disabled = locked;
    }

    if (!value) {

        scheduleIssueDetailRefresh();
    }
}

// =========================
// THÊM BÌNH LUẬN
// =========================

async function sendComment() {

    if (!canPerformDetailAction()) {

        return;
    }

    const content =

        $("commentContent").value.trim();

    if (!content) {

        showDetailMessage(

            "Vui lòng nhập nội dung bình luận",

            "warning"
        );

        return;
    }

    if (content.length > 5000) {

        showDetailMessage(

            "Bình luận không được vượt quá 5000 ký tự",

            "warning"
        );

        return;
    }

    setDetailBusy(true);

    try {

        await api(

            `${detailBaseUrl()}/comments`,

            "POST",

            { content }
        );

        $("commentContent").value = "";

        await loadComments();

        showDetailMessage(

            "Thêm bình luận thành công"
        );

    } catch (error) {

        showDetailMessage(

            error.message,

            "danger"
        );

    } finally {

        setDetailBusy(false);
    }
}

// =========================
// CHỈNH SỬA BÌNH LUẬN
// =========================

async function editComment(commentId) {

    if (!canPerformDetailAction()) {

        return;
    }

    const comment = detailComments.find(item =>

        String(item.commentId) ===

        String(commentId)
    );

    if (!comment?.canEdit) return;

    const content = prompt(

        "Chỉnh sửa bình luận",

        comment.content
    );

    if (content === null) return;

    if (!content.trim()

            || content.trim().length > 5000) {

        showDetailMessage(

            "Bình luận phải từ 1 đến 5000 ký tự",

            "warning"
        );

        return;
    }

    setDetailBusy(true);

    try {

        await api(

            `${detailBaseUrl()}/comments/${encodeURIComponent(commentId)}`,

            "PUT",

            { content: content.trim() }
        );

        await loadComments();

        showDetailMessage(

            "Cập nhật bình luận thành công"
        );

    } catch (error) {

        showDetailMessage(

            error.message,

            "danger"
        );

    } finally {

        setDetailBusy(false);
    }
}

// =========================
// XÓA BÌNH LUẬN
// =========================

async function deleteComment(commentId) {

    if (!canPerformDetailAction()) {

        return;
    }

    const comment = detailComments.find(item =>

        String(item.commentId) ===

        String(commentId)
    );

    if (!comment?.canDelete) return;

    if (!confirm("Bạn có muốn xóa bình luận này?")) {

        return;
    }

    setDetailBusy(true);

    try {

        await api(

            `${detailBaseUrl()}/comments/${encodeURIComponent(commentId)}`,

            "DELETE"
        );

        await loadComments();

        showDetailMessage(

            "Xóa bình luận thành công"
        );

    } catch (error) {

        showDetailMessage(

            error.message,

            "danger"
        );

    } finally {

        setDetailBusy(false);
    }
}

// =========================
// TẢI TÀI LIỆU LÊN
// =========================

async function uploadAttachment() {

    if (!canPerformDetailAction()) {

        return;
    }

    const file = $("attachmentFile").files[0];

    if (!file) {

        showDetailMessage(

            "Vui lòng chọn tài liệu",

            "warning"
        );

        return;
    }

    if (file.size === 0) {

        showDetailMessage(

            "Tài liệu không được để trống",

            "warning"
        );

        return;
    }

    if (file.size > 10 * 1024 * 1024) {

        showDetailMessage(

            "Dung lượng tài liệu không được vượt quá 10 MB",

            "warning"
        );

        return;
    }

    const allowedExtensions = [

        "pdf", "doc", "docx",

        "xls", "xlsx",

        "ppt", "pptx",

        "txt", "csv",

        "png", "jpg", "jpeg",

        "zip"
    ];

    const extension = file.name

        .split(".")

        .pop()

        .toLowerCase();

    if (!allowedExtensions.includes(extension)) {

        showDetailMessage(

            "Định dạng tài liệu không được hỗ trợ",

            "warning"
        );

        return;
    }

    if (!csrf) {

        showDetailMessage(

            "Không tìm thấy mã xác thực CSRF",

            "danger"
        );

        return;
    }

    const formData = new FormData();

    formData.append("file", file);

    setDetailBusy(true);

    try {

        const response = await fetch(

            `${detailBaseUrl()}/attachments`,

            {

                method: "POST",

                credentials: "same-origin",

                headers: {

                    "Accept": "application/json",

                    [csrf.headerName]: csrf.token
                },

                body: formData
            }
        );

        if (

            response.status === 401 ||

            (

                response.redirected &&

                response.url.includes("/login.html")
            )

        ) {

            window.location.href = "/login.html";

            return;
        }

        if (!response.ok) {

            const error = await response.json()

                .catch(() => ({}));

            throw new Error(

                error.message ||

                (

                    response.status === 413

                        ? "Dung lượng file quá lớn"

                        : "Không thể tải tài liệu lên"
                )
            );
        }

        $("attachmentFile").value = "";

        await loadAttachments();

        showDetailMessage(

            "Đính kèm tài liệu thành công"
        );

    } catch (error) {

        showDetailMessage(

            error.message,

            "danger"
        );

    } finally {

        setDetailBusy(false);
    }
}

// =========================
// XÓA TÀI LIỆU
// =========================

async function deleteAttachment(attachmentId) {

    if (!canPerformDetailAction()) {

        return;
    }

    const attachment = detailAttachments.find(item =>

        String(item.attachmentId) ===

        String(attachmentId)
    );

    if (!attachment?.canDelete) return;

    if (!confirm("Bạn có muốn xóa tài liệu này?")) {

        return;
    }

    setDetailBusy(true);

    try {

        await api(

            `${detailBaseUrl()}/attachments/${encodeURIComponent(attachmentId)}`,

            "DELETE"
        );

        await loadAttachments();

        showDetailMessage(

            "Xóa tài liệu thành công"
        );

    } catch (error) {

        showDetailMessage(

            error.message,

            "danger"
        );

    } finally {

        setDetailBusy(false);
    }
}

// =========================
// XỬ LÝ NÚT BÌNH LUẬN
// =========================

function handleCommentAction(event) {

    const editButton = event.target.closest(

        "[data-edit-comment]"
    );

    if (editButton) {

        editComment(

            editButton.dataset.editComment
        );

        return;
    }

    const deleteButton = event.target.closest(

        "[data-delete-comment]"
    );

    if (deleteButton) {

        deleteComment(

            deleteButton.dataset.deleteComment
        );
    }
}

// =========================
// XỬ LÝ NÚT TÀI LIỆU
// =========================

function handleAttachmentAction(event) {

    const deleteButton = event.target.closest(

        "[data-delete-attachment]"
    );

    if (deleteButton) {

        deleteAttachment(

            deleteButton.dataset.deleteAttachment
        );
    }
}