package com.kanban.project.service;

import com.kanban.project.dto.NotificationResponse;
import com.kanban.project.entity.*;
import com.kanban.project.repository.NotificationRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
@Transactional(readOnly = true)
public class NotificationService {

    private final NotificationRepository notificationRepository;

    private final ProjectService projectService;

    private final RealtimeService realtimeService;

    public NotificationService(
        NotificationRepository notificationRepository,
        ProjectService projectService,
        RealtimeService realtimeService
    ) {

        this.notificationRepository = notificationRepository;

        this.projectService = projectService;

        this.realtimeService = realtimeService;
    }

    // =========================
    // LẤY NGƯỜI DÙNG HIỆN TẠI
    // =========================

    private UserEntity getCurrentUser() {

        return projectService.getCurrentUser();
    }

    // =========================
    // TÌM THÔNG BÁO CÁ NHÂN
    // =========================

    private NotificationEntity findNotification(
        Long notificationId,
        Long userId
    ) {

        if (notificationId == null
                || notificationId <= 0) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "ID thông báo không hợp lệ"
            );
        }

        return notificationRepository

            .findByNotificationIdAndUser_UserId(
                notificationId,
                userId
            )

            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Không tìm thấy thông báo"
                )
            );
    }

    // =========================
    // KIỂM TRA QUYỀN TRUY CẬP
    // =========================

    private boolean canAccessIssue(
        IssueEntity issue
    ) {

        if (issue == null
                || issue.getProject() == null) {

            return false;
        }

        try {

            projectService.requireProjectRead(
                issue.getProject().getProjectId()
            );

            return true;

        } catch (ResponseStatusException exception) {

            int status = exception
                .getStatusCode()
                .value();

            if (status == 403 || status == 404) {

                return false;
            }

            throw exception;
        }
    }

    // =========================
    // CHUYỂN ĐỔI RESPONSE
    // =========================

    private NotificationResponse toResponse(
        NotificationEntity notification
    ) {

        NotificationResponse response =
            new NotificationResponse();

        response.setNotificationId(
            notification.getNotificationId()
        );

        response.setUserId(
            notification.getUser().getUserId()
        );

        response.setType(
            notification.getType()
        );

        response.setContent(
            notification.getContent()
        );

        response.setRead(
            Boolean.TRUE.equals(
                notification.getRead()
            )
        );

        response.setCreatedAt(
            notification.getCreatedAt()
        );

        IssueEntity issue =
            notification.getIssue();

        // Thông báo thành viên dự án
        // có thể không liên quan đến công việc

        if (issue == null) {

            return response;
        }

        // Kiểm tra quyền truy cập công việc

        if (!canAccessIssue(issue)) {

            response.setContent(
                "Bạn không còn quyền truy cập công việc này"
            );

            return response;
        }

        response.setIssueId(
            issue.getIssueId()
        );

        response.setIssueKey(
            issue.getIssueKey()
        );

        response.setIssueTitle(
            issue.getTitle()
        );

        response.setProjectId(
            issue.getProject().getProjectId()
        );

        response.setProjectName(
            issue.getProject().getName()
        );

        return response;
    }

    // =========================
    // LẤY DANH SÁCH THÔNG BÁO
    // =========================

    public List<NotificationResponse> getNotifications(
        boolean unreadOnly
    ) {

        UserEntity currentUser =
            getCurrentUser();

        Long userId =
            currentUser.getUserId();

        List<NotificationEntity> notifications;

        if (unreadOnly) {

            notifications = notificationRepository

                .findByUser_UserIdAndReadFalseOrderByCreatedAtDescNotificationIdDesc(
                    userId
                );

        } else {

            notifications = notificationRepository

                .findByUser_UserIdOrderByCreatedAtDescNotificationIdDesc(
                    userId
                );
        }

        return notifications

            .stream()

            .map(this::toResponse)

            .toList();
    }

    // =========================
    // ĐẾM THÔNG BÁO CHƯA ĐỌC
    // =========================

    public Map<String, Long> getUnreadCount() {

        UserEntity currentUser =
            getCurrentUser();

        long count = notificationRepository

            .countByUser_UserIdAndReadFalse(
                currentUser.getUserId()
            );

        return Map.of(
            "unreadCount",
            count
        );
    }

    // =========================
    // GỬI SỰ KIỆN REALTIME
    // =========================

    private void publishNotificationEvent(
        UserEntity recipient,
        String eventType
    ) {

        if (recipient == null

                || recipient.getUserId() == null

                || recipient.getEmail() == null

                || recipient.getEmail().isBlank()

                || !Boolean.TRUE.equals(
                    recipient.getActive()
                )) {

            return;
        }

        Map<String, Object> event = Map.of(

            "eventType", eventType,

            "userId", recipient.getUserId()
        );

        realtimeService.publishUserNotification(

            recipient.getEmail(),

            event
        );
    }

    // =========================
    // TẠO THÔNG BÁO MỚI
    // =========================

    @Transactional
    public void createNotification(
        UserEntity recipient,
        IssueEntity issue,
        String type,
        String content,
        Long actorId
    ) {

        // Kiểm tra người nhận

        if (recipient == null

                || recipient.getUserId() == null) {

            return;
        }

        // Không gửi cho tài khoản bị khóa

        if (!Boolean.TRUE.equals(
                recipient.getActive()
            )) {

            return;
        }

        // Không gửi cho chính người thao tác

        if (Objects.equals(
                recipient.getUserId(),
                actorId
            )) {

            return;
        }

        // Kiểm tra loại thông báo

        if (type == null

                || type.isBlank()

                || type.trim().length() > 50) {

            throw new IllegalArgumentException(
                "Loại thông báo không hợp lệ"
            );
        }

        // Kiểm tra nội dung thông báo

        if (content == null
                || content.isBlank()) {

            throw new IllegalArgumentException(
                "Nội dung thông báo không hợp lệ"
            );
        }

        NotificationEntity notification =
            new NotificationEntity();

        notification.setUser(recipient);

        // Cho phép issue bằng null
        // đối với thông báo thành viên dự án

        notification.setIssue(issue);

        notification.setType(type.trim());

        notification.setContent(content.trim());

        notification.setRead(false);

        // Lưu thông báo vào MySQL

        notificationRepository.saveAndFlush(
            notification
        );

        // Gửi sự kiện thông báo cá nhân

        publishNotificationEvent(
            recipient,
            "NOTIFICATION_CREATED"
        );
    }

    // =========================
    // ĐÁNH DẤU ĐÃ ĐỌC
    // =========================

    @Transactional
    public NotificationResponse markAsRead(
        Long notificationId
    ) {

        UserEntity currentUser =
            getCurrentUser();

        NotificationEntity notification =
            findNotification(
                notificationId,
                currentUser.getUserId()
            );

        if (!Boolean.TRUE.equals(
                notification.getRead()
            )) {

            notification.setRead(true);

            notificationRepository.saveAndFlush(
                notification
            );

            publishNotificationEvent(
                currentUser,
                "NOTIFICATION_READ"
            );
        }

        return toResponse(notification);
    }

    // =========================
    // ĐÁNH DẤU TẤT CẢ ĐÃ ĐỌC
    // =========================

    @Transactional
    public Map<String, Object> markAllAsRead() {

        UserEntity currentUser =
            getCurrentUser();

        int updated = notificationRepository

            .markAllAsRead(
                currentUser.getUserId()
            );

        if (updated > 0) {

            publishNotificationEvent(
                currentUser,
                "NOTIFICATIONS_READ_ALL"
            );
        }

        return Map.of(

            "message",
            "Đã đánh dấu tất cả thông báo là đã đọc",

            "updated",
            updated
        );
    }

    // =========================
    // XÓA THÔNG BÁO
    // =========================

    @Transactional
    public void deleteNotification(
        Long notificationId
    ) {

        UserEntity currentUser =
            getCurrentUser();

        NotificationEntity notification =
            findNotification(
                notificationId,
                currentUser.getUserId()
            );

        notificationRepository.delete(
            notification
        );

        notificationRepository.flush();

        publishNotificationEvent(
            currentUser,
            "NOTIFICATION_DELETED"
        );
    }
}