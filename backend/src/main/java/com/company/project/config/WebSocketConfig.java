package com.company.project.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.*;

/**
 * WebSocket configuration for real-time dashboard updates.
 * Enables STOMP messaging over WebSocket for live KPI and food submission notifications.
 */
@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    /**
     * Configure message broker for pub/sub messaging.
     * - /topic: for broadcasting to subscribers (e.g., dashboard updates)
     * - /app: application destination prefix for messages from clients
     */
    @Override
    public void configureMessageBroker(MessageBrokerRegistry config) {
        // Enable a simple in-memory broker for /topic destinations
        config.enableSimpleBroker("/topic");
        
        // Set application destination prefix for @MessageMapping
        config.setApplicationDestinationPrefixes("/app");
    }

    /**
     * Register STOMP endpoints that clients will use to connect to WebSocket server.
     * Endpoint: /ws with SockJS fallback for browsers that don't support WebSocket.
     */
    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws")
                .setAllowedOriginPatterns("*")  // Allow all origins in dev (restrict in production)
                .withSockJS();  // Enable SockJS fallback
    }
}
