const filterElement = id => document.getElementById(id);

document.addEventListener("DOMContentLoaded", () => {

    bindAdvancedFilterEvents();
});

function getAllBoardIssues() {

    if (!board || !board.columns) {

        return [];
    }

    return board.columns.flatMap(
        column => column.issues || []
    );
}

function loadAssigneeFilter() {

    const select = filterElement("assigneeFilter");

    const previousValue = select.value;

    const members = new Map();

    getAllBoardIssues().forEach(issue => {

        if (issue.assigneeId != null) {

            members.set(
                String(issue.assigneeId),

                issue.assigneeName ||
                "Người dùng " + issue.assigneeId
            );
        }
    });

    assignableUsers.forEach(user => {

        if (user.userId != null) {

            members.set(
                String(user.userId),

                user.fullName ||
                user.username ||
                "Người dùng " + user.userId
            );
        }
    });

    select.innerHTML = `
        <option value="">
            Tất cả thành viên
        </option>

        <option value="ME">
            Công việc của tôi
        </option>

        <option value="UNASSIGNED">
            Chưa phân công
        </option>
    `;

    const sortedMembers = Array.from(
        members.entries()
    ).sort((a, b) =>

        a[1].localeCompare(b[1], "vi")
    );

    sortedMembers.forEach(([userId, fullName]) => {

        const option = document.createElement("option");

        option.value = userId;

        option.textContent = fullName;

        select.appendChild(option);
    });

    const exists = Array.from(select.options)

        .some(option =>
            option.value === previousValue
        );

    select.value = exists ? previousValue : "";
}

function matchesAssigneeFilter(issue) {

    const selected =
        filterElement("assigneeFilter").value;

    if (!selected) {

        return true;
    }

    if (selected === "ME") {

        return issue.assigneeId != null

            && String(issue.assigneeId) ===
                String(currentUser?.userId);
    }

    if (selected === "UNASSIGNED") {

        return issue.assigneeId == null;
    }

    return String(issue.assigneeId) === selected;
}

function toLocalDateString(date) {

    const year = date.getFullYear();

    const month = String(
        date.getMonth() + 1
    ).padStart(2, "0");

    const day = String(
        date.getDate()
    ).padStart(2, "0");

    return `${year}-${month}-${day}`;
}

function isIssueCompleted(issue) {

    if (!board || !board.columns) {

        return false;
    }

    return board.columns.some(column =>

        column.statusCategory === "DONE"

        && column.issues.some(item =>

            String(item.issueId) ===
                String(issue.issueId)
        )
    );
}

function matchesDeadlineFilter(issue) {

    const selected =
        filterElement("deadlineFilter").value;

    if (!selected) {

        return true;
    }

    const completed = isIssueCompleted(issue);

    if (selected === "COMPLETED") {

        return completed;
    }

    const dueDate = issue.dueDate
        ? String(issue.dueDate).substring(0, 10)
        : null;

    if (selected === "NO_DEADLINE") {

        return !dueDate;
    }

    if (!dueDate || completed) {

        return false;
    }

    const today = new Date();

    const todayString =
        toLocalDateString(today);

    const nextSevenDays = new Date(today);

    nextSevenDays.setDate(
        nextSevenDays.getDate() + 7
    );

    const nextSevenDaysString =
        toLocalDateString(nextSevenDays);

    switch (selected) {

        case "OVERDUE":

            return dueDate < todayString;

        case "TODAY":

            return dueDate === todayString;

        case "NEXT_7_DAYS":

            return dueDate > todayString

                && dueDate <= nextSevenDaysString;

        default:

            return true;
    }
}

function matchesAdvancedFilters(issue) {

    return matchesAssigneeFilter(issue)

        && matchesDeadlineFilter(issue);
}

function hasAdvancedFilters() {

    return Boolean(

        filterElement("assigneeFilter").value

        ||

        filterElement("deadlineFilter").value
    );
}

function resetAdvancedFilters() {

    filterElement("assigneeFilter").value = "";

    filterElement("deadlineFilter").value = "";
}

function clearAllFilters() {

    if (busy || labelsBusy || detailBusy || boardLoading) {

        return;
    }

    filterElement("searchInput").value = "";

    filterElement("priorityFilter").value = "";

    filterElement("labelFilter").value = "";

    resetAdvancedFilters();

    renderBoard();
}

function refreshAdvancedFilters() {

    loadAssigneeFilter();

    const disabled = !board || boardLoading;

    filterElement("assigneeFilter").disabled =
        disabled;

    filterElement("deadlineFilter").disabled =
        disabled;

    filterElement("clearFiltersButton").disabled =
        disabled;
}

function bindAdvancedFilterEvents() {

    filterElement("assigneeFilter")

        .addEventListener("change", () => {

            if (!busy && !labelsBusy
                    && !detailBusy && !boardLoading) {

                renderBoard();
            }
        });

    filterElement("deadlineFilter")

        .addEventListener("change", () => {

            if (!busy && !labelsBusy
                    && !detailBusy && !boardLoading) {

                renderBoard();
            }
        });

    filterElement("clearFiltersButton")

        .addEventListener(
            "click",
            clearAllFilters
        );
}