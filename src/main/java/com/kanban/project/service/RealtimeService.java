package com.kanban.project.service;

import com.kanban.project.dto.RealtimeEvent;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.messaging.simp.SimpMessagingTemplate;

import org.springframework.stereotype.Service;

import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
public class RealtimeService {

    private static final Logger logger =
        LoggerFactory.getLogger(
            RealtimeService.class
        );

    private final SimpMessagingTemplate messagingTemplate;

    public RealtimeService(
            SimpMessagingTemplate messagingTemplate
    ) {

        this.messagingTemplate = messagingTemplate;
    }

    // =========================
    // GỬI SỰ KIỆN DỰ ÁN
    // =========================

    public void publishProjectEvent(
            String eventType,
            Long projectId,
            Long issueId,
            Long actorId
    ) {

        if (projectId == null
                || eventType == null) {

            return;
        }

        RealtimeEvent event =
            new RealtimeEvent(
                eventType,
                projectId,
                issueId,
                actorId
            );

        String destination =
            "/topic/projects/" + projectId;

        sendAfterCommit(() -> {

            messagingTemplate.convertAndSend(
                destination,
                event
            );

            logger.info(
                "Realtime event: {} - Project: {}",
                eventType,
                projectId
            );
        });
    }

    // =========================
    // GỬI THÔNG BÁO CÁ NHÂN
    // =========================

    public void publishUserNotification(
            String username,
            Object notification
    ) {

        if (username == null
                || username.isBlank()
                || notification == null) {

            return;
        }

        sendAfterCommit(() -> {

            messagingTemplate.convertAndSendToUser(
                username,
                "/queue/notifications",
                notification
            );

        });
    }

    // =========================
    // GỬI SAU KHI LƯU DATABASE
    // =========================

    private void sendAfterCommit(
            Runnable action
    ) {

        if (TransactionSynchronizationManager
                .isActualTransactionActive()
                && TransactionSynchronizationManager
                    .isSynchronizationActive()) {

            TransactionSynchronizationManager
                .registerSynchronization(

                    new TransactionSynchronization() {

                        @Override
                        public void afterCommit() {

                            executeSafely(action);
                        }
                    }
                );

        } else {

            executeSafely(action);
        }
    }

    private void executeSafely(
            Runnable action
    ) {

        try {

            action.run();

        } catch (RuntimeException exception) {

            logger.error(
                "Không thể gửi sự kiện Realtime",
                exception
            );
        }
    }
}