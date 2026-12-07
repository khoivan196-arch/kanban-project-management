package com.kanban.project.config;

import com.kanban.project.service.ProjectService;

import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessageType;
import org.springframework.messaging.simp.user.SimpUser;
import org.springframework.messaging.simp.user.SimpSession;
import org.springframework.messaging.simp.user.SimpUserRegistry;
import org.springframework.messaging.support.ChannelInterceptor;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.security.Principal;

@Component
public class WebSocketOutboundInterceptor
        implements ChannelInterceptor {

    private final ProjectService projectService;

    private final ObjectProvider<SimpUserRegistry>
        userRegistryProvider;

    public WebSocketOutboundInterceptor(
        ProjectService projectService,
        ObjectProvider<SimpUserRegistry> userRegistryProvider
    ) {

        this.projectService = projectService;

        this.userRegistryProvider = userRegistryProvider;
    }

    @Override
    public Message<?> preSend(
        Message<?> message,
        MessageChannel channel
    ) {

        SimpMessageType messageType =
            SimpMessageHeaderAccessor.getMessageType(
                message.getHeaders()
            );

        if (messageType != SimpMessageType.MESSAGE) {

            return message;
        }

        String destination =
            SimpMessageHeaderAccessor.getDestination(
                message.getHeaders()
            );

        if (destination == null
                || !destination.startsWith(
                    "/topic/projects/"
                )) {

            return message;
        }

        String sessionId =
            SimpMessageHeaderAccessor.getSessionId(
                message.getHeaders()
            );

        if (sessionId == null) {

            return null;
        }

        Principal principal =
            findSessionPrincipal(sessionId);

        if (!(principal instanceof Authentication authentication)
                || !authentication.isAuthenticated()) {

            return null;
        }

        SecurityContext previousContext =
            SecurityContextHolder.getContext();

        SecurityContext context =
            SecurityContextHolder.createEmptyContext();

        context.setAuthentication(authentication);

        SecurityContextHolder.setContext(context);

        try {

            Long projectId = Long.parseLong(
                destination.substring(
                    "/topic/projects/".length()
                )
            );

            projectService.getCurrentUser();

            projectService.requireProjectRead(projectId);

            return message;

        } catch (RuntimeException exception) {

            return null;

        } finally {

            SecurityContextHolder.setContext(
                previousContext
            );
        }
    }

    private Principal findSessionPrincipal(
        String sessionId
    ) {

        SimpUserRegistry userRegistry =
            userRegistryProvider.getIfAvailable();

        if (userRegistry == null) {

            return null;
        }

        for (SimpUser user : userRegistry.getUsers()) {

            SimpSession session =
                user.getSession(sessionId);

            if (session != null) {

                return user.getPrincipal();
            }
        }

        return null;
    }
}