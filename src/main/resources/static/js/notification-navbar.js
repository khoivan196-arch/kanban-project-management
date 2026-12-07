(() => {

    "use strict";

    // =========================
    // TẠO CHUÔNG THÔNG BÁO
    // =========================

    function createNotificationNavbar() {

        if (document.getElementById("notificationBell")) {
            return;
        }

        const navbar = document.querySelector(".navbar");

        if (!navbar) {
            return;
        }

        const userName =
            navbar.querySelector("#currentUserName");

        if (!userName) {
            return;
        }

        const accountContainer =
            userName.parentElement;

        const notificationContainer =
            document.createElement("div");

        notificationContainer.className = "dropdown";

        notificationContainer.innerHTML = `

            <button
                type="button"
                id="notificationBell"
                class="btn btn-outline-light position-relative"
                data-bs-toggle="dropdown"
                data-bs-auto-close="outside"
                aria-expanded="false"
                aria-label="Thông báo"
                title="Thông báo">

                <i class="bi bi-bell fs-5"></i>

                <span
                    id="notificationBadge"
                    class="position-absolute
                           top-0 start-100
                           translate-middle
                           badge rounded-pill
                           bg-danger d-none">

                    0

                </span>

            </button>

            <div class="dropdown-menu
                        dropdown-menu-end
                        p-0 shadow border-0">

                <div class="d-flex
                            align-items-center
                            justify-content-between
                            gap-3 p-3 border-bottom">

                    <h6 class="fw-bold mb-0">

                        <i class="bi bi-bell me-1"></i>

                        Thông báo

                    </h6>

                    <button
                        type="button"
                        id="notificationDropdownMarkAll"
                        class="btn btn-sm btn-link
                               text-decoration-none"
                        disabled>

                        Đọc tất cả

                    </button>

                </div>

                <div
                    id="notificationDropdownMessage"
                    class="d-none">

                </div>

                <div
                    id="notificationDropdownList"
                    class="list-group
                           list-group-flush
                           overflow-auto">

                    <div class="text-center p-4">

                        <div class="spinner-border
                                    spinner-border-sm
                                    text-primary">

                        </div>

                        <div class="small text-muted mt-2">

                            Đang tải thông báo...

                        </div>

                    </div>

                </div>

                <div class="p-2 border-top text-center">

                    <a href="/notifications.html"
                       class="btn btn-link
                              text-decoration-none">

                        Xem tất cả thông báo

                        <i class="bi bi-arrow-right ms-1"></i>

                    </a>

                </div>

            </div>
        `;

        accountContainer.prepend(
            notificationContainer
        );
    }

    // =========================
    // TẠO MENU SIDEBAR
    // =========================

    function createNotificationSidebar() {

        if (document.getElementById(
                "notificationSidebarLink"
            )) {

            return;
        }

        const sidebar =
            document.querySelector("aside");

        if (!sidebar) {
            return;
        }

        const existingLink =
            sidebar.querySelector(
                'a[href="/notifications.html"]'
            );

        if (existingLink) {
            return;
        }

        const menu =
            sidebar.querySelector(".nav");

        if (!menu) {
            return;
        }

        const link =
            document.createElement("a");

        link.id = "notificationSidebarLink";

        link.href = "/notifications.html";

        link.className =
            "nav-link d-flex align-items-center";

        link.innerHTML = `

            <i class="bi bi-bell me-2"></i>

            <span>Notifications</span>

            <span
                id="notificationSidebarBadge"
                class="badge bg-danger ms-auto d-none">

                0

            </span>
        `;

        const dashboard = menu.querySelector(

            '[data-future="Dashboard"], ' +

            '#dashboardButton, ' +

            'a[href="/dashboard.html"]'
        );

        if (dashboard) {

            menu.insertBefore(link, dashboard);

        } else {

            menu.appendChild(link);
        }
    }

    // =========================
    // ĐỒNG BỘ SỐ THÔNG BÁO
    // =========================

    function syncNotificationBadge() {

        const navbarBadge =
            document.getElementById(
                "notificationBadge"
            );

        const sidebarBadge =
            document.getElementById(
                "notificationSidebarBadge"
            );

        if (!navbarBadge || !sidebarBadge) {
            return;
        }

        function updateBadge() {

            sidebarBadge.textContent =
                navbarBadge.textContent;

            sidebarBadge.classList.toggle(

                "d-none",

                navbarBadge.classList.contains(
                    "d-none"
                )
            );
        }

        const observer = new MutationObserver(
            updateBadge
        );

        observer.observe(navbarBadge, {

            attributes: true,

            childList: true,

            characterData: true,

            subtree: true
        });

        updateBadge();
    }

    // =========================
    // KHỞI TẠO GIAO DIỆN
    // =========================

    function initializeNotificationNavbar() {

        createNotificationNavbar();

        createNotificationSidebar();

        syncNotificationBadge();
    }

    if (document.readyState === "loading") {

        document.addEventListener(

            "DOMContentLoaded",

            initializeNotificationNavbar
        );

    } else {

        initializeNotificationNavbar();
    }

})();