package com.company.project.testutil;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.test.context.support.WithSecurityContextFactory;

import java.util.Collections;
import java.util.List;

/**
 * Security Test Utilities
 * Helpers for testing secured endpoints
 */
public class SecurityTestUtil {

    public static void authenticateUser(String username, String role) {
        List<GrantedAuthority> authorities = Collections.singletonList(
            new SimpleGrantedAuthority("ROLE_" + role)
        );
        
        UserDetails userDetails = User.builder()
            .username(username)
            .password("password")
            .authorities(authorities)
            .build();
        
        Authentication authentication = new UsernamePasswordAuthenticationToken(
            userDetails, null, authorities
        );
        
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
    }

    public static void clearAuthentication() {
        SecurityContextHolder.clearContext();
    }

    public static String createAuthHeader(String token) {
        return "Bearer " + token;
    }

    public static UserDetails createMockUserDetails(String username) {
        return User.builder()
            .username(username)
            .password("encoded-password")
            .authorities("ROLE_USER")
            .build();
    }

    public static UserDetails createMockAdminDetails(String username) {
        return User.builder()
            .username(username)
            .password("encoded-password")
            .authorities("ROLE_ADMIN", "ROLE_USER")
            .build();
    }
}
