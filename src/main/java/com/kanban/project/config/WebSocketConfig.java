package com.kanban.project.config;

import org.springframework.context.annotation.Configuration;

import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;

import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig
        implements WebSocketMessageBrokerConfigurer {

    private final WebSocketAuthorizationInterceptor
        authorizationInterceptor;

    private final WebSocketOutboundInterceptor
        outboundInterceptor;

    public WebSocketConfig(
        WebSocketAuthorizationInterceptor
            authorizationInterceptor,

        WebSocketOutboundInterceptor
            outboundInterceptor
    ) {

        this.authorizationInterceptor =
            authorizationInterceptor;

        this.outboundInterceptor =
            outboundInterceptor;
    }

    @Override
    public void configureMessageBroker(
        MessageBrokerRegistry config
    ) {

        config.enableSimpleBroker(
            "/topic",
            "/queue"
        );

        config.setApplicationDestinationPrefixes(
            "/app"
        );

        config.setUserDestinationPrefix(
            "/user"
        );
    }

    @Override
    public void registerStompEndpoints(
        StompEndpointRegistry registry
    ) {

        registry.addEndpoint("/ws");
    }

    @Override
    public void configureClientInboundChannel(
        ChannelRegistration registration
    ) {

        registration.interceptors(
            authorizationInterceptor
        );
    }

    @Override
    public void configureClientOutboundChannel(
        ChannelRegistration registration
    ) {

        registration.interceptors(
            outboundInterceptor
        );
    }
}