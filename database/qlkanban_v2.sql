-- phpMyAdmin SQL Dump
-- version 5.2.3
-- https://www.phpmyadmin.net/
--
-- Máy chủ: 127.0.0.1:3306
-- Thời gian đã tạo: Th12 02, 2026 lúc 06:53 AM
-- Phiên bản máy phục vụ: 8.4.7
-- Phiên bản PHP: 8.3.28

SET SQL_MODE = "NO_AUTO_VALUE_ON_ZERO";
START TRANSACTION;
SET time_zone = "+00:00";


/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!40101 SET NAMES utf8mb4 */;

--
-- Cơ sở dữ liệu: `qlkanban_v2`
--

-- --------------------------------------------------------

--
-- Cấu trúc bảng cho bảng `board_columns`
--

DROP TABLE IF EXISTS `board_columns`;
CREATE TABLE IF NOT EXISTS `board_columns` (
  `column_id` bigint NOT NULL AUTO_INCREMENT,
  `project_id` bigint NOT NULL,
  `name` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `position` int NOT NULL,
  `status_category` enum('TODO','IN_PROGRESS','REVIEW','DONE') COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`column_id`),
  UNIQUE KEY `uq_column_position` (`project_id`,`position`),
  UNIQUE KEY `uq_column_name` (`project_id`,`name`),
  UNIQUE KEY `uq_project_column` (`project_id`,`column_id`)
) ;

--
-- Đang đổ dữ liệu cho bảng `board_columns`
--

INSERT INTO `board_columns` (`column_id`, `project_id`, `name`, `position`, `status_category`) VALUES
(1, 1, 'TO DO', 0, 'TODO'),
(2, 1, 'IN PROGRESS', 1, 'IN_PROGRESS'),
(3, 1, 'REVIEW', 2, 'REVIEW'),
(4, 1, 'DONE', 3, 'DONE'),
(5, 2, 'TO DO', 0, 'TODO'),
(6, 2, 'IN PROGRESS', 1, 'IN_PROGRESS'),
(7, 2, 'REVIEW', 2, 'REVIEW'),
(8, 2, 'DONE', 3, 'DONE'),
(9, 3, 'TO DO', 0, 'TODO'),
(10, 3, 'IN PROGRESS', 1, 'IN_PROGRESS'),
(11, 3, 'REVIEW', 2, 'REVIEW'),
(12, 3, 'DONE', 3, 'DONE'),
(13, 4, 'TO DO', 0, 'TODO'),
(14, 4, 'IN PROGRESS', 1, 'IN_PROGRESS'),
(15, 4, 'REVIEW', 2, 'REVIEW'),
(16, 4, 'DONE', 3, 'DONE');

-- --------------------------------------------------------

--
-- Cấu trúc bảng cho bảng `issues`
--

DROP TABLE IF EXISTS `issues`;
CREATE TABLE IF NOT EXISTS `issues` (
  `issue_id` bigint NOT NULL AUTO_INCREMENT,
  `project_id` bigint NOT NULL,
  `column_id` bigint NOT NULL,
  `issue_key` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  `title` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `description` text COLLATE utf8mb4_unicode_ci,
  `issue_type` enum('TASK','BUG','STORY') COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'TASK',
  `priority` enum('HIGHEST','HIGH','MEDIUM','LOW','LOWEST') COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'MEDIUM',
  `reporter_id` bigint NOT NULL,
  `assignee_id` bigint DEFAULT NULL,
  `reviewer_id` bigint DEFAULT NULL,
  `start_date` date DEFAULT NULL,
  `due_date` date DEFAULT NULL,
  `position` int NOT NULL DEFAULT '0',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`issue_id`),
  UNIQUE KEY `issue_key` (`issue_key`),
  KEY `reporter_id` (`reporter_id`),
  KEY `project_id_2` (`project_id`,`assignee_id`),
  KEY `project_id_3` (`project_id`,`reviewer_id`),
  KEY `idx_issues_board` (`project_id`,`column_id`,`position`),
  KEY `idx_issues_assignee` (`assignee_id`),
  KEY `idx_issues_reviewer` (`reviewer_id`),
  KEY `idx_issues_due_date` (`due_date`)
) ;

--
-- Đang đổ dữ liệu cho bảng `issues`
--

INSERT INTO `issues` (`issue_id`, `project_id`, `column_id`, `issue_key`, `title`, `description`, `issue_type`, `priority`, `reporter_id`, `assignee_id`, `reviewer_id`, `start_date`, `due_date`, `position`, `created_at`, `updated_at`) VALUES
(1, 1, 1, 'KAN-001', 'Thiết kế Database', 'Thiết kế ERD và các bảng MySQL', 'TASK', 'HIGH', 2, 4, 5, '2026-11-01', '2026-11-10', 0, '2026-11-25 14:09:55', '2026-11-29 17:32:21'),
(2, 1, 4, 'KAN-002', 'Xây dựng chức năng đăng nhập', 'Đăng nhập bằng Spring Security', 'TASK', 'HIGHEST', 3, 4, 5, '2026-11-20', '2026-11-30', 1, '2026-11-25 14:09:55', '2026-11-29 16:25:48'),
(3, 1, 3, 'KAN-003', 'Xây dựng chức năng xóa dự án', 'ADMIN được phép xóa mềm dự án', 'TASK', 'HIGH', 2, 4, 5, NULL, '2026-12-05', 2, '2026-11-25 14:09:55', '2026-11-29 17:32:31'),
(4, 1, 3, 'KAN-004', 'Kiểm thử phân quyền', 'Kiểm thử quyền của từng tài khoản', 'TASK', 'HIGH', 3, 5, 10, '2026-11-20', '2026-11-30', 1, '2026-11-25 14:09:55', '2026-11-29 16:24:53'),
(5, 1, 2, 'KAN-005', 'Lỗi kéo thả vào cột trống', 'Không thể kéo Task vào cột Kanban trống', 'BUG', 'HIGH', 5, NULL, NULL, NULL, '2026-12-05', 2, '2026-11-25 14:09:55', '2026-11-29 17:32:40'),
(6, 1, 3, 'KAN-006', 'Thiết kế Dashboard', 'Hiển thị thống kê tiến độ dự án', 'STORY', 'MEDIUM', 7, 8, 5, '2026-11-25', '2026-12-10', 0, '2026-11-25 14:09:55', '2026-11-29 16:24:53'),
(7, 1, 2, 'KAN-007', 'Cấu hình môi trường triển khai', 'Thiết lập Spring Boot và MySQL', 'TASK', 'MEDIUM', 3, 9, 10, NULL, '2026-12-15', 1, '2026-11-25 14:09:55', '2026-11-29 17:32:40'),
(8, 2, 6, 'ECOM-001', 'Xây dựng giỏ hàng', 'Thêm và xóa sản phẩm trong giỏ hàng', 'TASK', 'HIGH', 4, 3, 5, NULL, '2026-12-15', 0, '2026-11-25 14:09:55', '2026-12-02 13:46:40'),
(9, 2, 5, 'ECOM-002', 'Thiết kế trang chủ', 'Thiết kế giao diện website bán hàng', 'TASK', 'MEDIUM', 4, 8, 5, '2026-11-25', '2026-12-10', 0, '2026-11-25 14:09:55', '2026-12-02 13:46:33'),
(10, 3, 9, 'MOB-001', 'Thiết kế màn hình đặt vé', 'Xây dựng giao diện đặt vé trực tuyến', 'STORY', 'MEDIUM', 2, 8, 5, NULL, '2027-01-10', 0, '2026-11-25 14:09:55', '2026-11-25 14:09:55'),
(11, 1, 4, 'KAN-A0E2F023B22B49DF8247', 'dd', 'đ', 'TASK', 'HIGHEST', 1, NULL, 7, '2026-12-02', '2026-12-03', 0, '2026-11-26 20:38:23', '2026-11-29 16:24:53'),
(12, 1, 1, 'KAN-C8238ED46F4F4FE19011', 'ss', 'ss', 'TASK', 'HIGH', 3, 7, 8, NULL, NULL, 1, '2026-11-26 20:56:00', '2026-11-29 17:32:40'),
(13, 1, 2, 'KAN-BDE745CCA3C24E98B893', 'đ', 'đ', 'TASK', 'MEDIUM', 4, NULL, NULL, NULL, NULL, 0, '2026-11-26 20:57:13', '2026-11-29 16:37:48'),
(14, 1, 2, 'KAN-7D5B27CCCE5D4B19B146', 'ss', 'đ', 'TASK', 'HIGH', 1, 8, 8, '2026-11-19', '2026-11-25', 3, '2026-11-29 16:27:38', '2026-11-29 17:32:40');

-- --------------------------------------------------------

--
-- Cấu trúc bảng cho bảng `issue_attachments`
--

DROP TABLE IF EXISTS `issue_attachments`;
CREATE TABLE IF NOT EXISTS `issue_attachments` (
  `attachment_id` bigint NOT NULL AUTO_INCREMENT,
  `issue_id` bigint NOT NULL,
  `user_id` bigint NOT NULL,
  `file_name` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `file_url` varchar(500) COLLATE utf8mb4_unicode_ci NOT NULL,
  `file_size` bigint NOT NULL DEFAULT '0',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`attachment_id`),
  KEY `issue_id` (`issue_id`),
  KEY `user_id` (`user_id`)
) ;

--
-- Đang đổ dữ liệu cho bảng `issue_attachments`
--

INSERT INTO `issue_attachments` (`attachment_id`, `issue_id`, `user_id`, `file_name`, `file_url`, `file_size`, `created_at`) VALUES
(1, 1, 4, 'kanban_erd.png', '/uploads/kanban_erd.png', 204800, '2026-11-25 14:09:55'),
(2, 5, 5, 'drag_drop_bug.png', '/uploads/drag_drop_bug.png', 102400, '2026-11-25 14:09:55'),
(3, 6, 8, 'dashboard_design.png', '/uploads/dashboard_design.png', 307200, '2026-11-25 14:09:55'),
(4, 9, 3, 'Screenshot 2026-11-25 124057.png', '30cf564b-bdde-4728-b6fb-b909acbe2bef.png', 276820, '2026-11-26 21:35:17');

-- --------------------------------------------------------

--
-- Cấu trúc bảng cho bảng `issue_comments`
--

DROP TABLE IF EXISTS `issue_comments`;
CREATE TABLE IF NOT EXISTS `issue_comments` (
  `comment_id` bigint NOT NULL AUTO_INCREMENT,
  `issue_id` bigint NOT NULL,
  `user_id` bigint NOT NULL,
  `content` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`comment_id`),
  KEY `user_id` (`user_id`),
  KEY `idx_comments_issue` (`issue_id`,`created_at`)
) ENGINE=InnoDB AUTO_INCREMENT=11 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Đang đổ dữ liệu cho bảng `issue_comments`
--

INSERT INTO `issue_comments` (`comment_id`, `issue_id`, `user_id`, `content`, `created_at`, `updated_at`) VALUES
(1, 1, 2, 'Đã thống nhất thiết kế Database.', '2026-11-25 14:09:55', NULL),
(2, 2, 4, 'Đang xây dựng chức năng đăng nhập.', '2026-11-25 14:09:55', NULL),
(3, 2, 5, 'Tester sẽ kiểm tra sau khi hoàn thành.', '2026-11-25 14:09:55', NULL),
(4, 3, 2, 'Chỉ ADMIN được phép xóa dự án.', '2026-11-25 14:09:55', NULL),
(5, 4, 5, 'Đang kiểm tra phân quyền.', '2026-11-25 14:09:55', NULL),
(6, 5, 5, 'Phát hiện lỗi kéo thả vào cột trống.', '2026-11-25 14:09:55', NULL),
(7, 6, 8, 'Đang thiết kế giao diện Dashboard.', '2026-11-25 14:09:55', NULL),
(8, 5, 3, 'ddd', '2026-11-26 21:31:55', NULL),
(9, 7, 3, 'gggg', '2026-11-26 21:32:31', NULL),
(10, 1, 1, 'xoa data', '2026-11-29 17:51:29', NULL);

-- --------------------------------------------------------

--
-- Cấu trúc bảng cho bảng `issue_labels`
--

DROP TABLE IF EXISTS `issue_labels`;
CREATE TABLE IF NOT EXISTS `issue_labels` (
  `issue_id` bigint NOT NULL,
  `label_id` bigint NOT NULL,
  PRIMARY KEY (`issue_id`,`label_id`),
  KEY `label_id` (`label_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Đang đổ dữ liệu cho bảng `issue_labels`
--

INSERT INTO `issue_labels` (`issue_id`, `label_id`) VALUES
(5, 1),
(6, 1),
(2, 2),
(3, 2),
(1, 3),
(7, 3),
(2, 4),
(4, 5),
(5, 5),
(7, 6),
(9, 7),
(8, 8),
(10, 9);

--
-- Bẫy `issue_labels`
--
DROP TRIGGER IF EXISTS `trg_issue_label_insert`;
DELIMITER $$
CREATE TRIGGER `trg_issue_label_insert` BEFORE INSERT ON `issue_labels` FOR EACH ROW BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM issues i
        JOIN labels l
            ON i.project_id = l.project_id
        WHERE i.issue_id = NEW.issue_id
          AND l.label_id = NEW.label_id
    ) THEN
        SIGNAL SQLSTATE '45000'
        SET MESSAGE_TEXT = 'Label va Issue phai cung du an';
    END IF;
END
$$
DELIMITER ;
DROP TRIGGER IF EXISTS `trg_issue_label_update`;
DELIMITER $$
CREATE TRIGGER `trg_issue_label_update` BEFORE UPDATE ON `issue_labels` FOR EACH ROW BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM issues i
        JOIN labels l
            ON i.project_id = l.project_id
        WHERE i.issue_id = NEW.issue_id
          AND l.label_id = NEW.label_id
    ) THEN
        SIGNAL SQLSTATE '45000'
        SET MESSAGE_TEXT = 'Label va Issue phai cung du an';
    END IF;
END
$$
DELIMITER ;

-- --------------------------------------------------------

--
-- Cấu trúc bảng cho bảng `labels`
--

DROP TABLE IF EXISTS `labels`;
CREATE TABLE IF NOT EXISTS `labels` (
  `label_id` bigint NOT NULL AUTO_INCREMENT,
  `project_id` bigint NOT NULL,
  `name` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  `color` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '#64748b',
  PRIMARY KEY (`label_id`),
  UNIQUE KEY `uq_project_label` (`project_id`,`name`)
) ENGINE=InnoDB AUTO_INCREMENT=10 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Đang đổ dữ liệu cho bảng `labels`
--

INSERT INTO `labels` (`label_id`, `project_id`, `name`, `color`) VALUES
(1, 1, 'Frontend', '#2563eb'),
(2, 1, 'Backend', '#7c3aed'),
(3, 1, 'Database', '#16a34a'),
(4, 1, 'Security', '#dc2626'),
(5, 1, 'Testing', '#d97706'),
(6, 1, 'DevOps', '#0891b2'),
(7, 2, 'Frontend', '#2563eb'),
(8, 2, 'Backend', '#7c3aed'),
(9, 3, 'Mobile', '#db2777');

-- --------------------------------------------------------

--
-- Cấu trúc bảng cho bảng `notifications`
--

DROP TABLE IF EXISTS `notifications`;
CREATE TABLE IF NOT EXISTS `notifications` (
  `notification_id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `issue_id` bigint DEFAULT NULL,
  `type` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  `content` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `is_read` tinyint(1) NOT NULL DEFAULT '0',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`notification_id`),
  KEY `issue_id` (`issue_id`),
  KEY `idx_notifications_unread` (`user_id`,`is_read`,`created_at`)
) ENGINE=InnoDB AUTO_INCREMENT=14 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Đang đổ dữ liệu cho bảng `notifications`
--

INSERT INTO `notifications` (`notification_id`, `user_id`, `issue_id`, `type`, `content`, `is_read`, `created_at`) VALUES
(1, 4, 2, 'ISSUE_ASSIGNED', 'Bạn được giao công việc KAN-002.', 0, '2026-11-25 14:09:55'),
(2, 5, 2, 'REVIEW_ASSIGNED', 'Bạn được chỉ định kiểm thử KAN-002.', 0, '2026-11-25 14:09:55'),
(3, 3, 5, 'BUG_CREATED', 'Tester vừa báo cáo lỗi KAN-005.', 0, '2026-11-25 14:09:55'),
(4, 8, 6, 'ISSUE_ASSIGNED', 'Bạn được giao thiết kế Dashboard.', 0, '2026-11-25 14:09:55'),
(5, 2, 1, 'ISSUE_COMPLETED', 'Công việc KAN-001 đã hoàn thành.', 1, '2026-11-25 14:09:55'),
(6, 2, 1, 'COMMENT_CREATED', 'System Administrator đã bình luận trong công việc KAN-001: Thiết kế Database', 0, '2026-11-29 17:51:29'),
(7, 4, 1, 'COMMENT_CREATED', 'System Administrator đã bình luận trong công việc KAN-001: Thiết kế Database', 0, '2026-11-29 17:51:29'),
(8, 5, 1, 'COMMENT_CREATED', 'System Administrator đã bình luận trong công việc KAN-001: Thiết kế Database', 0, '2026-11-29 17:51:29'),
(9, 9, NULL, 'PROJECT_MEMBER_ADDED', 'System Administrator đã thêm bạn vào dự án E-Commerce Website (ECOM) với vai trò Member.', 0, '2026-11-29 17:59:03'),
(10, 10, NULL, 'PROJECT_MEMBER_ADDED', 'System Administrator đã thêm bạn vào dự án E-Commerce Website (ECOM) với vai trò Member.', 0, '2026-11-29 17:59:10'),
(11, 5, NULL, 'PROJECT_MEMBER_ADDED', 'System Administrator đã thêm bạn vào dự án đ (SSS) với vai trò Team Lead.', 0, '2026-11-29 18:13:11'),
(12, 8, 9, 'ISSUE_MOVED', 'System Administrator đã chuyển công việc ECOM-002: Thiết kế trang chủ sang cột TO DO', 0, '2026-12-02 13:46:34'),
(13, 3, 8, 'ISSUE_MOVED', 'System Administrator đã chuyển công việc ECOM-001: Xây dựng giỏ hàng sang cột IN PROGRESS', 0, '2026-12-02 13:46:40');

-- --------------------------------------------------------

--
-- Cấu trúc bảng cho bảng `projects`
--

DROP TABLE IF EXISTS `projects`;
CREATE TABLE IF NOT EXISTS `projects` (
  `project_id` bigint NOT NULL AUTO_INCREMENT,
  `workspace_id` bigint NOT NULL,
  `project_key` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL,
  `name` varchar(150) COLLATE utf8mb4_unicode_ci NOT NULL,
  `description` text COLLATE utf8mb4_unicode_ci,
  `status` enum('PLANNING','IN_PROGRESS','ON_HOLD','COMPLETED','CANCELLED') COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'PLANNING',
  `start_date` date DEFAULT NULL,
  `end_date` date DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `deleted_at` datetime DEFAULT NULL,
  PRIMARY KEY (`project_id`),
  UNIQUE KEY `project_key` (`project_key`),
  KEY `idx_projects_workspace` (`workspace_id`,`deleted_at`)
) ;

--
-- Đang đổ dữ liệu cho bảng `projects`
--

INSERT INTO `projects` (`project_id`, `workspace_id`, `project_key`, `name`, `description`, `status`, `start_date`, `end_date`, `created_at`, `deleted_at`) VALUES
(1, 1, 'KAN', 'KanbanFlow', 'Hệ thống quản lý dự án theo Kanban', 'IN_PROGRESS', '2026-11-01', '2026-12-31', '2026-11-25 14:09:55', NULL),
(2, 1, 'ECOM', 'E-Commerce Website', 'Website thương mại điện tử', 'IN_PROGRESS', '2026-11-10', '2027-01-31', '2026-11-25 14:09:55', NULL),
(3, 2, 'MOB', 'Mobile Booking App', 'Ứng dụng đặt vé trực tuyến', 'PLANNING', '2026-11-15', '2027-02-28', '2026-11-25 14:09:55', NULL),
(4, 3, 'SSS', 'đ', 'dd', 'PLANNING', '2026-11-10', '2026-11-26', '2026-11-29 18:12:58', NULL);

--
-- Bẫy `projects`
--
DROP TRIGGER IF EXISTS `trg_project_start_insert`;
DELIMITER $$
CREATE TRIGGER `trg_project_start_insert` BEFORE INSERT ON `projects` FOR EACH ROW BEGIN
    IF NEW.status = 'IN_PROGRESS' THEN
        SIGNAL SQLSTATE '45000'
        SET MESSAGE_TEXT = 'Phai tao du an o trang thai PLANNING';
    END IF;
END
$$
DELIMITER ;
DROP TRIGGER IF EXISTS `trg_project_start_update`;
DELIMITER $$
CREATE TRIGGER `trg_project_start_update` BEFORE UPDATE ON `projects` FOR EACH ROW BEGIN
    IF NEW.status = 'IN_PROGRESS'
       AND NEW.deleted_at IS NULL THEN

        IF (
            SELECT COUNT(*)
            FROM project_members
            WHERE project_id = NEW.project_id
              AND project_role = 'OWNER_PM'
        ) <> 1 THEN
            SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'Du an phai co mot Project Manager';
        END IF;

        IF (
            SELECT COUNT(*)
            FROM project_members
            WHERE project_id = NEW.project_id
              AND project_role = 'TEAM_LEAD'
        ) <> 1 THEN
            SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'Du an phai co mot Team Lead';
        END IF;

    END IF;
END
$$
DELIMITER ;

-- --------------------------------------------------------

--
-- Cấu trúc bảng cho bảng `project_members`
--

DROP TABLE IF EXISTS `project_members`;
CREATE TABLE IF NOT EXISTS `project_members` (
  `project_member_id` bigint NOT NULL AUTO_INCREMENT,
  `project_id` bigint NOT NULL,
  `user_id` bigint NOT NULL,
  `project_role` enum('OWNER_PM','TEAM_LEAD','MEMBER','VIEWER') COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'MEMBER',
  `joined_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `unique_leader_role` varchar(20) COLLATE utf8mb4_unicode_ci GENERATED ALWAYS AS ((case when (`project_role` in (_utf8mb4'OWNER_PM',_utf8mb4'TEAM_LEAD')) then `project_role` else NULL end)) STORED,
  PRIMARY KEY (`project_member_id`),
  UNIQUE KEY `uq_project_member` (`project_id`,`user_id`),
  UNIQUE KEY `uq_project_leader` (`project_id`,`unique_leader_role`),
  KEY `idx_pm_user` (`user_id`)
) ENGINE=InnoDB AUTO_INCREMENT=25 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Đang đổ dữ liệu cho bảng `project_members`
--

INSERT INTO `project_members` (`project_member_id`, `project_id`, `user_id`, `project_role`, `joined_at`) VALUES
(1, 1, 2, 'OWNER_PM', '2026-11-25 14:09:55'),
(2, 1, 3, 'TEAM_LEAD', '2026-11-25 14:09:55'),
(3, 1, 4, 'MEMBER', '2026-11-25 14:09:55'),
(4, 1, 5, 'MEMBER', '2026-11-25 14:09:55'),
(5, 1, 6, 'VIEWER', '2026-11-25 14:09:55'),
(6, 1, 7, 'MEMBER', '2026-11-25 14:09:55'),
(7, 1, 8, 'MEMBER', '2026-11-25 14:09:55'),
(8, 1, 9, 'MEMBER', '2026-11-25 14:09:55'),
(9, 1, 10, 'MEMBER', '2026-11-25 14:09:55'),
(10, 2, 2, 'OWNER_PM', '2026-11-25 14:09:55'),
(11, 2, 4, 'TEAM_LEAD', '2026-11-25 14:09:55'),
(12, 2, 3, 'MEMBER', '2026-11-25 14:09:55'),
(13, 2, 5, 'MEMBER', '2026-11-25 14:09:55'),
(14, 2, 7, 'MEMBER', '2026-11-25 14:09:55'),
(15, 2, 8, 'MEMBER', '2026-11-25 14:09:55'),
(16, 3, 2, 'OWNER_PM', '2026-11-25 14:09:55'),
(17, 3, 3, 'TEAM_LEAD', '2026-11-25 14:09:55'),
(18, 3, 4, 'MEMBER', '2026-11-25 14:09:55'),
(19, 3, 5, 'MEMBER', '2026-11-25 14:09:55'),
(20, 3, 8, 'MEMBER', '2026-11-25 14:09:55'),
(21, 3, 9, 'MEMBER', '2026-11-25 14:09:55'),
(22, 2, 9, 'MEMBER', '2026-11-29 17:59:03'),
(23, 2, 10, 'MEMBER', '2026-11-29 17:59:10'),
(24, 4, 5, 'TEAM_LEAD', '2026-11-29 18:13:11');

--
-- Bẫy `project_members`
--
DROP TRIGGER IF EXISTS `trg_project_member_insert`;
DELIMITER $$
CREATE TRIGGER `trg_project_member_insert` BEFORE INSERT ON `project_members` FOR EACH ROW BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM projects p
        JOIN workspace_members wm
            ON p.workspace_id = wm.workspace_id
        WHERE p.project_id = NEW.project_id
          AND wm.user_id = NEW.user_id
    ) THEN
        SIGNAL SQLSTATE '45000'
        SET MESSAGE_TEXT = 'Thanh vien phai thuoc Workspace';
    END IF;
END
$$
DELIMITER ;
DROP TRIGGER IF EXISTS `trg_project_member_update`;
DELIMITER $$
CREATE TRIGGER `trg_project_member_update` BEFORE UPDATE ON `project_members` FOR EACH ROW BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM projects p
        JOIN workspace_members wm
            ON p.workspace_id = wm.workspace_id
        WHERE p.project_id = NEW.project_id
          AND wm.user_id = NEW.user_id
    ) THEN
        SIGNAL SQLSTATE '45000'
        SET MESSAGE_TEXT = 'Thanh vien phai thuoc Workspace';
    END IF;
END
$$
DELIMITER ;

-- --------------------------------------------------------

--
-- Cấu trúc bảng cho bảng `users`
--

DROP TABLE IF EXISTS `users`;
CREATE TABLE IF NOT EXISTS `users` (
  `user_id` bigint NOT NULL AUTO_INCREMENT,
  `username` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  `email` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `password_hash` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `full_name` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `system_role` enum('ADMIN','USER') COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'USER',
  `job_position` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  `avatar_url` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `is_active` tinyint(1) NOT NULL DEFAULT '0',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `admin_guard` tinyint GENERATED ALWAYS AS ((case when (`system_role` = _utf8mb4'ADMIN') then 1 else NULL end)) STORED,
  PRIMARY KEY (`user_id`),
  UNIQUE KEY `username` (`username`),
  UNIQUE KEY `email` (`email`),
  UNIQUE KEY `uq_single_admin` (`admin_guard`),
  KEY `idx_users_active` (`is_active`)
) ENGINE=InnoDB AUTO_INCREMENT=12 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Đang đổ dữ liệu cho bảng `users`
--

INSERT INTO `users` (`user_id`, `username`, `email`, `password_hash`, `full_name`, `system_role`, `job_position`, `avatar_url`, `is_active`, `created_at`) VALUES
(1, 'admin', 'admin@gmail.com', '$2a$10$qz1Zs6sXD3IOWO4GviRK0uwdx.2mjw5Ns08Eve0UwzdYJ5eHtd8HG', 'System Administrator', 'ADMIN', 'ADMIN', NULL, 1, '2026-11-25 14:09:55'),
(2, 'nguyenan', 'nguyenan@gmail.com', '$2a$10$qz1Zs6sXD3IOWO4GviRK0uwdx.2mjw5Ns08Eve0UwzdYJ5eHtd8HG', 'Nguyễn Văn An', 'USER', 'PM', NULL, 1, '2026-11-25 14:09:55'),
(3, 'tranbinh', 'tranbinh@gmail.com', '$2a$10$qz1Zs6sXD3IOWO4GviRK0uwdx.2mjw5Ns08Eve0UwzdYJ5eHtd8HG', 'Trần Văn Bình', 'USER', 'DEV', NULL, 1, '2026-11-25 14:09:55'),
(4, 'lecuong', 'lecuong@gmail.com', '$2a$10$qz1Zs6sXD3IOWO4GviRK0uwdx.2mjw5Ns08Eve0UwzdYJ5eHtd8HG', 'Lê Văn Cường', 'USER', 'DEV', NULL, 1, '2026-11-25 14:09:55'),
(5, 'phamduong', 'phamduong@gmail.com', '$2a$10$qz1Zs6sXD3IOWO4GviRK0uwdx.2mjw5Ns08Eve0UwzdYJ5eHtd8HG', 'Phạm Thị Dương', 'USER', 'TESTER', NULL, 1, '2026-11-25 14:09:55'),
(6, 'hoangha', 'hoangha@gmail.com', '$2a$10$qz1Zs6sXD3IOWO4GviRK0uwdx.2mjw5Ns08Eve0UwzdYJ5eHtd8HG', 'Hoàng Thu Hà', 'USER', 'CLIENT', NULL, 1, '2026-11-25 14:09:55'),
(7, 'vominh', 'vominh@gmail.com', '$2a$10$qz1Zs6sXD3IOWO4GviRK0uwdx.2mjw5Ns08Eve0UwzdYJ5eHtd8HG', 'Võ Hoàng Minh', 'USER', 'BA', NULL, 1, '2026-11-25 14:09:55'),
(8, 'danglinh', 'danglinh@gmail.com', '$2a$10$qz1Zs6sXD3IOWO4GviRK0uwdx.2mjw5Ns08Eve0UwzdYJ5eHtd8HG', 'Đặng Thùy Linh', 'USER', 'UI_UX', NULL, 1, '2026-11-25 14:09:55'),
(9, 'buihuy', 'buihuy@gmail.com', '$2a$10$qz1Zs6sXD3IOWO4GviRK0uwdx.2mjw5Ns08Eve0UwzdYJ5eHtd8HG', 'Bùi Quốc Huy', 'USER', 'DEVOPS', NULL, 1, '2026-11-25 14:09:55'),
(10, 'ngoctram', 'ngoctram@gmail.com', '$2a$10$qz1Zs6sXD3IOWO4GviRK0uwdx.2mjw5Ns08Eve0UwzdYJ5eHtd8HG', 'Nguyễn Ngọc Trâm', 'USER', 'QC', NULL, 1, '2026-11-25 14:09:55'),
(11, 'huyenan', 'huyenan@gmail.com', '$2a$10$oD3t9GUvnnBvIbuo5y96BuJDAyibioWGYQfPK31xkRHb9KMsFY74a', 'Ngô Huyên An', 'USER', 'QA', NULL, 1, '2026-11-28 17:17:55');

--
-- Bẫy `users`
--
DROP TRIGGER IF EXISTS `trg_protect_admin_delete`;
DELIMITER $$
CREATE TRIGGER `trg_protect_admin_delete` BEFORE DELETE ON `users` FOR EACH ROW BEGIN
    IF OLD.system_role = 'ADMIN' THEN
        SIGNAL SQLSTATE '45000'
        SET MESSAGE_TEXT = 'Khong duoc xoa ADMIN';
    END IF;
END
$$
DELIMITER ;
DROP TRIGGER IF EXISTS `trg_protect_admin_update`;
DELIMITER $$
CREATE TRIGGER `trg_protect_admin_update` BEFORE UPDATE ON `users` FOR EACH ROW BEGIN
    IF OLD.system_role = 'ADMIN'
       AND (
           NEW.system_role <> 'ADMIN'
           OR NEW.is_active = FALSE
       ) THEN
        SIGNAL SQLSTATE '45000'
        SET MESSAGE_TEXT = 'Khong duoc ha quyen hoac khoa ADMIN';
    END IF;
END
$$
DELIMITER ;

-- --------------------------------------------------------

--
-- Cấu trúc bảng cho bảng `workspaces`
--

DROP TABLE IF EXISTS `workspaces`;
CREATE TABLE IF NOT EXISTS `workspaces` (
  `workspace_id` bigint NOT NULL AUTO_INCREMENT,
  `name` varchar(150) COLLATE utf8mb4_unicode_ci NOT NULL,
  `description` text COLLATE utf8mb4_unicode_ci,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `deleted_at` datetime DEFAULT NULL,
  PRIMARY KEY (`workspace_id`)
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Đang đổ dữ liệu cho bảng `workspaces`
--

INSERT INTO `workspaces` (`workspace_id`, `name`, `description`, `created_at`, `deleted_at`) VALUES
(1, 'Software Development', 'Phòng phát triển phần mềm', '2026-11-25 14:09:55', NULL),
(2, 'Mobile Development', 'Phòng phát triển ứng dụng di động', '2026-11-25 14:09:55', NULL),
(3, 'dd', 'dd', '2026-11-25 17:10:26', NULL),
(4, 'dat55', 'ok22', '2026-11-26 19:34:10', NULL),
(5, '22', '333', '2026-11-26 20:09:31', '2026-11-26 20:49:48');

-- --------------------------------------------------------

--
-- Cấu trúc bảng cho bảng `workspace_members`
--

DROP TABLE IF EXISTS `workspace_members`;
CREATE TABLE IF NOT EXISTS `workspace_members` (
  `workspace_member_id` bigint NOT NULL AUTO_INCREMENT,
  `workspace_id` bigint NOT NULL,
  `user_id` bigint NOT NULL,
  `joined_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`workspace_member_id`),
  UNIQUE KEY `uq_workspace_member` (`workspace_id`,`user_id`),
  KEY `user_id` (`user_id`)
) ENGINE=InnoDB AUTO_INCREMENT=29 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Đang đổ dữ liệu cho bảng `workspace_members`
--

INSERT INTO `workspace_members` (`workspace_member_id`, `workspace_id`, `user_id`, `joined_at`) VALUES
(1, 1, 2, '2026-11-25 14:09:55'),
(2, 1, 3, '2026-11-25 14:09:55'),
(3, 1, 4, '2026-11-25 14:09:55'),
(4, 1, 5, '2026-11-25 14:09:55'),
(5, 1, 6, '2026-11-25 14:09:55'),
(6, 1, 7, '2026-11-25 14:09:55'),
(7, 1, 8, '2026-11-25 14:09:55'),
(8, 1, 9, '2026-11-25 14:09:55'),
(9, 1, 10, '2026-11-25 14:09:55'),
(10, 2, 2, '2026-11-25 14:09:55'),
(11, 2, 3, '2026-11-25 14:09:55'),
(12, 2, 4, '2026-11-25 14:09:55'),
(13, 2, 5, '2026-11-25 14:09:55'),
(14, 2, 8, '2026-11-25 14:09:55'),
(15, 2, 9, '2026-11-25 14:09:55'),
(17, 3, 9, '2026-11-25 17:21:22'),
(18, 3, 5, '2026-11-26 18:52:03'),
(19, 3, 8, '2026-11-26 18:53:56'),
(20, 3, 3, '2026-11-26 18:54:02'),
(21, 4, 6, '2026-11-26 19:34:43'),
(22, 4, 2, '2026-11-26 19:35:38'),
(23, 5, 5, '2026-11-26 20:09:38'),
(27, 5, 4, '2026-11-26 20:10:32'),
(28, 4, 5, '2026-11-29 18:12:21');

--
-- Bẫy `workspace_members`
--
DROP TRIGGER IF EXISTS `trg_workspace_member_delete`;
DELIMITER $$
CREATE TRIGGER `trg_workspace_member_delete` BEFORE DELETE ON `workspace_members` FOR EACH ROW BEGIN
    IF EXISTS (
        SELECT 1
        FROM project_members pm
        JOIN projects p
            ON pm.project_id = p.project_id
        WHERE p.workspace_id = OLD.workspace_id
          AND pm.user_id = OLD.user_id
    ) THEN
        SIGNAL SQLSTATE '45000'
        SET MESSAGE_TEXT = 'Nhan vien van dang thuoc du an';
    END IF;
END
$$
DELIMITER ;

--
-- Ràng buộc đối với các bảng kết xuất
--

--
-- Ràng buộc cho bảng `board_columns`
--
ALTER TABLE `board_columns`
  ADD CONSTRAINT `board_columns_ibfk_1` FOREIGN KEY (`project_id`) REFERENCES `projects` (`project_id`) ON DELETE CASCADE;

--
-- Ràng buộc cho bảng `issues`
--
ALTER TABLE `issues`
  ADD CONSTRAINT `issues_ibfk_1` FOREIGN KEY (`project_id`) REFERENCES `projects` (`project_id`) ON DELETE CASCADE,
  ADD CONSTRAINT `issues_ibfk_2` FOREIGN KEY (`project_id`,`column_id`) REFERENCES `board_columns` (`project_id`, `column_id`) ON DELETE RESTRICT,
  ADD CONSTRAINT `issues_ibfk_3` FOREIGN KEY (`reporter_id`) REFERENCES `users` (`user_id`) ON DELETE RESTRICT,
  ADD CONSTRAINT `issues_ibfk_4` FOREIGN KEY (`project_id`,`assignee_id`) REFERENCES `project_members` (`project_id`, `user_id`) ON DELETE RESTRICT,
  ADD CONSTRAINT `issues_ibfk_5` FOREIGN KEY (`project_id`,`reviewer_id`) REFERENCES `project_members` (`project_id`, `user_id`) ON DELETE RESTRICT;

--
-- Ràng buộc cho bảng `issue_attachments`
--
ALTER TABLE `issue_attachments`
  ADD CONSTRAINT `issue_attachments_ibfk_1` FOREIGN KEY (`issue_id`) REFERENCES `issues` (`issue_id`) ON DELETE CASCADE,
  ADD CONSTRAINT `issue_attachments_ibfk_2` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`) ON DELETE RESTRICT;

--
-- Ràng buộc cho bảng `issue_comments`
--
ALTER TABLE `issue_comments`
  ADD CONSTRAINT `issue_comments_ibfk_1` FOREIGN KEY (`issue_id`) REFERENCES `issues` (`issue_id`) ON DELETE CASCADE,
  ADD CONSTRAINT `issue_comments_ibfk_2` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`) ON DELETE RESTRICT;

--
-- Ràng buộc cho bảng `issue_labels`
--
ALTER TABLE `issue_labels`
  ADD CONSTRAINT `issue_labels_ibfk_1` FOREIGN KEY (`issue_id`) REFERENCES `issues` (`issue_id`) ON DELETE CASCADE,
  ADD CONSTRAINT `issue_labels_ibfk_2` FOREIGN KEY (`label_id`) REFERENCES `labels` (`label_id`) ON DELETE CASCADE;

--
-- Ràng buộc cho bảng `labels`
--
ALTER TABLE `labels`
  ADD CONSTRAINT `labels_ibfk_1` FOREIGN KEY (`project_id`) REFERENCES `projects` (`project_id`) ON DELETE CASCADE;

--
-- Ràng buộc cho bảng `notifications`
--
ALTER TABLE `notifications`
  ADD CONSTRAINT `notifications_ibfk_1` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`) ON DELETE CASCADE,
  ADD CONSTRAINT `notifications_ibfk_2` FOREIGN KEY (`issue_id`) REFERENCES `issues` (`issue_id`) ON DELETE SET NULL;

--
-- Ràng buộc cho bảng `projects`
--
ALTER TABLE `projects`
  ADD CONSTRAINT `projects_ibfk_1` FOREIGN KEY (`workspace_id`) REFERENCES `workspaces` (`workspace_id`) ON DELETE RESTRICT;

--
-- Ràng buộc cho bảng `project_members`
--
ALTER TABLE `project_members`
  ADD CONSTRAINT `project_members_ibfk_1` FOREIGN KEY (`project_id`) REFERENCES `projects` (`project_id`) ON DELETE CASCADE,
  ADD CONSTRAINT `project_members_ibfk_2` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`) ON DELETE RESTRICT;

--
-- Ràng buộc cho bảng `workspace_members`
--
ALTER TABLE `workspace_members`
  ADD CONSTRAINT `workspace_members_ibfk_1` FOREIGN KEY (`workspace_id`) REFERENCES `workspaces` (`workspace_id`) ON DELETE CASCADE,
  ADD CONSTRAINT `workspace_members_ibfk_2` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`) ON DELETE RESTRICT;
COMMIT;

/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
