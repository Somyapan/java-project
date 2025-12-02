package com.company.project.security;

import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AuthenticationFailureBadCredentialsEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.stereotype.Component;

/**
 * Security event listener for audit trail and logging.
 * Tracks successful and failed authentication attempts.
 */
@Component
public class AuthenticationAuditListener {

    @EventListener
    public void onAuthenticationSuccess(AuthenticationSuccessEvent event) {
        String username = event.getAuthentication().getName();
        String ipAddress = getClientIp(event);
        org.slf4j.LoggerFactory.getLogger(this.getClass())
            .info("AUTH_SUCCESS: User '{}' authenticated from IP '{}'", username, ipAddress);
    }

    @EventListener
    public void onAuthenticationFailure(AuthenticationFailureBadCredentialsEvent event) {
        String username = event.getAuthentication().getName();
        org.slf4j.LoggerFactory.getLogger(this.getClass())
            .warn("AUTH_FAILURE: Failed login attempt for user '{}': {}", username, event.getException().getMessage());
    }

    private String getClientIp(Object event) {
        // Attempt to extract IP from event context if available
        return "N/A";
    }
}
