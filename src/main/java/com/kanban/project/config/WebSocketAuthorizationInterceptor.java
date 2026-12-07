package com.kanban.project.config;

import com.kanban.project.service.ProjectService;

import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import org.springframework.stereotype.Component;

@Component
public class WebSocketAuthorizationInterceptor
        implements ChannelInterceptor {

    private final ProjectService projectService;

    public WebSocketAuthorizationInterceptor(
            ProjectService projectService
    ) {

        this.projectService = projectService;
    }

    @Override
    public Message<?> preSend(
            Message<?> message,
            MessageChannel channel
    ) {

        StompHeaderAccessor accessor =
            MessageHeaderAccessor.getAccessor(
                message,
                StompHeaderAccessor.class
            );

        if (accessor == null) {

            return message;
        }

        StompCommand command = accessor.getCommand();

        if (command == null
                || command == StompCommand.DISCONNECT
                || command == StompCommand.UNSUBSCRIBE) {

            return message;
        }

        if (!(accessor.getUser()
                instanceof Authentication authentication)
                || !authentication.isAuthenticated()) {

            throw new AccessDeniedException(
                "Bạn chưa đăng nhập"
            );
        }

        SecurityContext previousContext =
            SecurityContextHolder.getContext();

        SecurityContext context =
            SecurityContextHolder.createEmptyContext();

        context.setAuthentication(authentication);

        SecurityContextHolder.setContext(context);

        try {

            projectService.getCurrentUser();

            if (command == StompCommand.CONNECT
                    || command == StompCommand.STOMP) {

                return message;
            }

            if (command == StompCommand.SUBSCRIBE) {

                authorizeSubscription(
                    accessor.getDestination()
                );

                return message;
            }

            throw new AccessDeniedException(
                "Không được phép gửi dữ liệu trực tiếp qua WebSocket"
            );

        } finally {

            SecurityContextHolder.setContext(
                previousContext
            );
        }
    }

    private void authorizeSubscription(
            String destination
    ) {

        if (destination == null) {

            throw new AccessDeniedException(
                "Kênh WebSocket không hợp lệ"
            );
        }

        if ("/user/queue/notifications"
                .equals(destination)) {

            return;
        }

        if (!destination.matches(
                "^/topic/projects/[1-9][0-9]*$")) {

            throw new AccessDeniedException(
                "Không có quyền đăng ký kênh này"
            );
        }

        Long projectId;

        try {

            projectId = Long.parseLong(
                destination.substring(
                    "/topic/projects/".length()
                )
            );

        } catch (NumberFormatException exception) {

            throw new AccessDeniedException(
                "Mã dự án không hợp lệ"
            );
        }

        projectService.requireProjectRead(
            projectId
        );
    }
}