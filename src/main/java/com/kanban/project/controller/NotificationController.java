package com.kanban.project.controller;

import com.kanban.project.dto.NotificationResponse;
import com.kanban.project.service.NotificationService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(
        NotificationService notificationService
    ) {
        this.notificationService = notificationService;
    }

    // =========================
    // LẤY DANH SÁCH THÔNG BÁO
    // =========================

    @GetMapping
    public ResponseEntity<List<NotificationResponse>>
        getNotifications(
            @RequestParam(
                name = "unreadOnly",
                defaultValue = "false"
            )
            boolean unreadOnly
        ) {

        return ResponseEntity.ok(
            notificationService.getNotifications(
                unreadOnly
            )
        );
    }

    // =========================
    // ĐẾM THÔNG BÁO CHƯA ĐỌC
    // =========================

    @GetMapping("/unread-count")
    public ResponseEntity<Map<String, Long>>
        getUnreadCount() {

        return ResponseEntity.ok(
            notificationService.getUnreadCount()
        );
    }

    // =========================
    // ĐÁNH DẤU ĐÃ ĐỌC
    // =========================

    @PatchMapping("/{notificationId}/read")
    public ResponseEntity<NotificationResponse>
        markAsRead(
            @PathVariable("notificationId")
            Long notificationId
        ) {

        return ResponseEntity.ok(
            notificationService.markAsRead(
                notificationId
            )
        );
    }

    // =========================
    // ĐÁNH DẤU TẤT CẢ ĐÃ ĐỌC
    // =========================

    @PatchMapping("/read-all")
    public ResponseEntity<Map<String, Object>>
        markAllAsRead() {

        return ResponseEntity.ok(
            notificationService.markAllAsRead()
        );
    }

    // =========================
    // XÓA THÔNG BÁO
    // =========================

    @DeleteMapping("/{notificationId}")
    public ResponseEntity<Void>
        deleteNotification(
            @PathVariable("notificationId")
            Long notificationId
        ) {

        notificationService.deleteNotification(
            notificationId
        );

        return ResponseEntity.noContent().build();
    }
}