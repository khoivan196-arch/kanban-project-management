package com.kanban.project.repository;

import com.kanban.project.entity.NotificationEntity;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface NotificationRepository
        extends JpaRepository<NotificationEntity, Long> {

    List<NotificationEntity>
        findByUser_UserIdOrderByCreatedAtDescNotificationIdDesc(
            Long userId
        );

    List<NotificationEntity>
        findByUser_UserIdAndReadFalseOrderByCreatedAtDescNotificationIdDesc(
            Long userId
        );

    Optional<NotificationEntity>
        findByNotificationIdAndUser_UserId(
            Long notificationId,
            Long userId
        );

    long countByUser_UserIdAndReadFalse(
        Long userId
    );

    @Modifying(
        clearAutomatically = true,
        flushAutomatically = true
    )
    @Query("""
        UPDATE NotificationEntity n
        SET n.read = true
        WHERE n.user.userId = :userId
        AND n.read = false
        """)
    int markAllAsRead(
        @Param("userId") Long userId
    );
}