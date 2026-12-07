let projectLabels = [];

let issueLabelMap = {};

let labelsBusy = false;

let labelsLoadVersion = 0;

let labelManagerModal = null;

const labelElement = id => document.getElementById(id);

document.addEventListener("DOMContentLoaded", () => {

    labelManagerModal = new bootstrap.Modal(
        labelElement("labelManagerModal")
    );

    bindLabelEvents();
});

function canManageLabels() {

    return ["ADMIN", "OWNER_PM", "TEAM_LEAD"]
        .includes(currentRole());
}

function canDeleteLabels() {

    return ["ADMIN", "OWNER_PM"]
        .includes(currentRole());
}

function safeLabelColor(color) {

    return /^#[0-9a-fA-F]{6}$/.test(color || "")
        ? color
        : "#64748b";
}

function labelTextColor(color) {

    const hex = safeLabelColor(color).substring(1);

    const r = parseInt(hex.substring(0, 2), 16);

    const g = parseInt(hex.substring(2, 4), 16);

    const b = parseInt(hex.substring(4, 6), 16);

    const brightness =
        (r * 299 + g * 587 + b * 114) / 1000;

    return brightness > 150 ? "#212529" : "#ffffff";
}

function renderLabelBadge(label) {

    const color = safeLabelColor(label.color);

    return `
        <span class="badge rounded-pill me-1 mb-1"
              style="background-color:${color};
                     color:${labelTextColor(color)}">

            ${escapeHtml(label.name)}

        </span>
    `;
}

function renderIssueLabels(issueId) {

    const labels = issueLabelMap[issueId] || [];

    return labels.map(renderLabelBadge).join("");
}

async function loadProjectLabels() {

    const requestedProjectId = projectId;

    const version = ++labelsLoadVersion;

    projectLabels = [];

    issueLabelMap = {};

    if (!requestedProjectId) {

        renderLabelFilter();

        return;
    }

    try {

        const [labels, mappings] = await Promise.all([

            api(`/api/projects/${requestedProjectId}/labels`),

            api(`/api/projects/${requestedProjectId}/issue-labels`)

        ]);

        if (version !== labelsLoadVersion
                || String(projectId) !== String(requestedProjectId)) {

            return;
        }

        projectLabels = labels || [];

        issueLabelMap = mappings || {};

        renderLabelFilter();

        renderLabelManager();

    } catch (error) {

        if (version === labelsLoadVersion) {

            showMessage(
                "Không thể tải Labels: " + error.message,
                "danger"
            );
        }
    }
}

function renderLabelFilter() {

    const select = labelElement("labelFilter");

    const previousValue = select.value;

    select.innerHTML = `
        <option value="">Tất cả nhãn</option>
    `;

    projectLabels.forEach(label => {

        const option = document.createElement("option");

        option.value = label.labelId;

        option.textContent = label.name;

        select.appendChild(option);
    });

    if (projectLabels.some(
            label => String(label.labelId) === previousValue)) {

        select.value = previousValue;
    }

    labelElement("manageLabelsButton")
        .classList.toggle(
            "d-none",
            !board || !canManageLabels()
        );
}

function matchesLabelFilter(issue) {

    const selectedLabelId =
        labelElement("labelFilter").value;

    if (!selectedLabelId) {

        return true;
    }

    const labels = issueLabelMap[issue.issueId] || [];

    return labels.some(label =>
        String(label.labelId) === selectedLabelId
    );
}

function showLabelMessage(message, type = "danger") {

    const element = labelElement("labelMessage");

    element.className = `alert alert-${type}`;

    element.textContent = message;
}

function hideLabelMessage() {

    labelElement("labelMessage").className =
        "alert d-none";

    labelElement("labelMessage").textContent = "";
}

function resetLabelForm() {

    labelElement("labelId").value = "";

    labelElement("labelName").value = "";

    labelElement("labelColor").value = "#64748b";

    labelElement("saveLabelButton").textContent =
        "Tạo nhãn";
}

function renderLabelManager() {

    const container = labelElement("labelList");

    if (!projectLabels.length) {

        container.innerHTML = `
            <div class="text-secondary text-center py-3">
                Chưa có nhãn nào
            </div>
        `;

        return;
    }

    container.innerHTML = projectLabels.map(label => `

        <div class="list-group-item d-flex
                    align-items-center justify-content-between">

            <div>
                ${renderLabelBadge(label)}
            </div>

            <div class="d-flex gap-2">

                ${canManageLabels() ? `

                    <button type="button"
                            class="btn btn-sm btn-outline-primary"
                            data-edit-label="${label.labelId}">

                        <i class="bi bi-pencil"></i>

                    </button>

                ` : ""}

                ${canDeleteLabels() ? `

                    <button type="button"
                            class="btn btn-sm btn-outline-danger"
                            data-delete-label="${label.labelId}">

                        <i class="bi bi-trash"></i>

                    </button>

                ` : ""}

            </div>

        </div>

    `).join("");
}

function openLabelManager() {

    if (!projectId || !canManageLabels()
            || labelsBusy || busy || detailBusy) {

        return;
    }

    resetLabelForm();

    hideLabelMessage();

    renderLabelManager();

    labelManagerModal.show();
}

function editLabel(labelId) {

    if (labelsBusy || !canManageLabels()) {

        return;
    }

    const label = projectLabels.find(item =>
        String(item.labelId) === String(labelId)
    );

    if (!label) {

        return;
    }

    labelElement("labelId").value = label.labelId;

    labelElement("labelName").value = label.name;

    labelElement("labelColor").value =
        safeLabelColor(label.color);

    labelElement("saveLabelButton").textContent =
        "Lưu thay đổi";

    hideLabelMessage();
}

function setLabelsBusy(value) {

    labelsBusy = value;

    labelElement("saveLabelButton").disabled = value;

    labelElement("cancelLabelEdit").disabled = value;

    labelElement("addIssueLabelButton").disabled = value;

    labelElement("projectSelect").disabled = value;

    labelElement("labelFilter").disabled =
        value || boardLoading || !board;

    if (!value && board && !boardLoading) {

        renderBoard();
    }
}

async function saveLabel(event) {

    event.preventDefault();

    if (labelsBusy || !projectId || !canManageLabels()) {

        return;
    }

    const requestedProjectId = projectId;

    const labelId = labelElement("labelId").value;

    const name = labelElement("labelName").value.trim();

    const color = labelElement("labelColor").value;

    if (!name || name.length > 50) {

        showLabelMessage(
            "Tên nhãn phải từ 1 đến 50 ký tự"
        );

        return;
    }

    setLabelsBusy(true);

    try {

        const baseUrl =
            `/api/projects/${requestedProjectId}/labels`;

        await api(
            labelId ? `${baseUrl}/${labelId}` : baseUrl,
            {
                method: labelId ? "PUT" : "POST",

                body: JSON.stringify({
                    name,
                    color
                })
            }
        );

        await loadProjectLabels();

        renderBoard();

        resetLabelForm();

        showLabelMessage(
            labelId
                ? "Cập nhật nhãn thành công"
                : "Tạo nhãn thành công",
            "success"
        );

    } catch (error) {

        showLabelMessage(error.message);

    } finally {

        setLabelsBusy(false);
    }
}

async function deleteLabel(labelId) {

    if (labelsBusy || !canDeleteLabels()) {

        return;
    }

    if (!confirm(
        "Xóa nhãn này khỏi tất cả công việc trong dự án?"
    )) {

        return;
    }

    setLabelsBusy(true);

    try {

        await api(
            `/api/projects/${projectId}/labels/${labelId}`,
            {
                method: "DELETE"
            }
        );

        await loadProjectLabels();

        renderBoard();

        resetLabelForm();

        showLabelMessage(
            "Xóa nhãn thành công",
            "success"
        );

    } catch (error) {

        showLabelMessage(error.message);

    } finally {

        setLabelsBusy(false);
    }
}

function hideIssueLabelPanel() {

    labelElement("issueLabelsPanel")
        .classList.add("d-none");

    labelElement("issueLabelList").innerHTML = "";

    labelElement("issueLabelSelect").innerHTML = "";

    labelElement("issueLabelMessage").className =
        "alert d-none";
}

function showIssueLabelMessage(message) {

    const element = labelElement("issueLabelMessage");

    element.className = "alert alert-danger mt-2";

    element.textContent = message;
}

function renderIssueLabelPanel(issue) {

    hideIssueLabelPanel();

    if (!issue || !issue.issueId) {

        return;
    }

    const editable = canEdit(issue);

    const labels = issueLabelMap[issue.issueId] || [];

    labelElement("issueLabelsPanel")
        .classList.remove("d-none");

    labelElement("issueLabelControls")
        .classList.toggle("d-none", !editable);

    labelElement("issueLabelList").innerHTML =
        labels.length
            ? labels.map(label => `

                <span class="badge rounded-pill me-1 mb-1"
                      style="background-color:${safeLabelColor(label.color)};
                             color:${labelTextColor(label.color)}">

                    ${escapeHtml(label.name)}

                    ${editable ? `

                        <button type="button"
                                class="btn btn-sm p-0 border-0 text-reset ms-1"
                                data-remove-label="${label.labelId}">

                            <i class="bi bi-x-lg"></i>

                        </button>

                    ` : ""}

                </span>

            `).join("")
            : '<span class="text-secondary small">Chưa có nhãn</span>';

    const select = labelElement("issueLabelSelect");

    select.innerHTML = `
        <option value="">Chọn nhãn</option>
    `;

    projectLabels.filter(label =>

        !labels.some(item =>
            String(item.labelId) === String(label.labelId)
        )

    ).forEach(label => {

        const option = document.createElement("option");

        option.value = label.labelId;

        option.textContent = label.name;

        select.appendChild(option);
    });
}

async function changeIssueLabel(labelId, method) {

    if (labelsBusy || busy || detailBusy || !labelId) {

        return;
    }

    const issueId = labelElement("issueId").value;

    const issue = findIssue(issueId);

    if (!issue || !canEdit(issue)) {

        return;
    }

    const requestedProjectId = projectId;

    setLabelsBusy(true);

    try {

        const labels = await api(

            `/api/projects/${requestedProjectId}/issues/${issueId}/labels/${labelId}`,

            {
                method
            }
        );

        if (String(projectId) !== String(requestedProjectId)) {

            return;
        }

        issueLabelMap[issueId] = labels || [];

        renderBoard();

        if (String(labelElement("issueId").value)
                === String(issueId)) {

            renderIssueLabelPanel(issue);
        }

    } catch (error) {

        showIssueLabelMessage(error.message);

    } finally {

        setLabelsBusy(false);
    }
}

function bindLabelEvents() {

    labelElement("manageLabelsButton")
        .addEventListener("click", openLabelManager);

    labelElement("labelForm")
        .addEventListener("submit", saveLabel);

    labelElement("cancelLabelEdit")
        .addEventListener("click", resetLabelForm);

		labelElement("labelFilter")
		    .addEventListener("change", () => {

		        if (!busy && !labelsBusy && !boardLoading) {

		            renderBoard();
		        }
		    });

    labelElement("labelList")
        .addEventListener("click", event => {

            const editButton =
                event.target.closest("[data-edit-label]");

            const deleteButton =
                event.target.closest("[data-delete-label]");

            if (editButton) {

                editLabel(editButton.dataset.editLabel);
            }

            if (deleteButton) {

                deleteLabel(deleteButton.dataset.deleteLabel);
            }
        });

    labelElement("addIssueLabelButton")
        .addEventListener("click", () => {

            const labelId =
                labelElement("issueLabelSelect").value;

            changeIssueLabel(labelId, "PUT");
        });

    labelElement("issueLabelList")
        .addEventListener("click", event => {

            const button =
                event.target.closest("[data-remove-label]");

            if (button) {

                changeIssueLabel(
                    button.dataset.removeLabel,
                    "DELETE"
                );
            }
        });

    labelElement("labelManagerModal")
        .addEventListener("hide.bs.modal", event => {

            if (labelsBusy) {

                event.preventDefault();
            }
        });

    labelElement("issueModal")
        .addEventListener("hide.bs.modal", event => {

            if (labelsBusy) {

                event.preventDefault();
            }
        });

    labelElement("issueModal")
        .addEventListener(
            "hidden.bs.modal",
            hideIssueLabelPanel
        );
}