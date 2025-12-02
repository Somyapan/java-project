package com.company.project.security;

import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Simple rate limiting filter to prevent brute-force login attempts.
 * Limits requests to /login POST to 5 per minute per IP address.
 */
@Component
public class RateLimitingFilter extends OncePerRequestFilter {

    private static final int MAX_REQUESTS = 5;
    private static final long TIME_WINDOW_MS = 60 * 1000; // 1 minute
    private static final String LOGIN_ENDPOINT = "/login";

    private final ConcurrentHashMap<String, Long[]> requestTimestamps = new ConcurrentHashMap<>();

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, 
                                   FilterChain filterChain) throws ServletException, IOException {
        String method = request.getMethod();
        String path = request.getRequestURI();

        // Apply rate limiting to POST /login
        if ("POST".equals(method) && path.contains(LOGIN_ENDPOINT)) {
            String clientIp = getClientIp(request);
            if (!isRateLimitOk(clientIp)) {
                response.setStatus(429); // HTTP 429 Too Many Requests
                response.getWriter().write("{\"error\": \"Too many login attempts. Please try again later.\"}");
                response.setContentType("application/json");
                return;
            }
        }

        filterChain.doFilter(request, response);
    }

    private String getClientIp(HttpServletRequest request) {
        String clientIp = request.getHeader("X-Forwarded-For");
        if (clientIp != null && !clientIp.isEmpty()) {
            clientIp = clientIp.split(",")[0];
        } else {
            clientIp = request.getRemoteAddr();
        }
        return clientIp;
    }

    private boolean isRateLimitOk(String clientIp) {
        long now = System.currentTimeMillis();
        Long[] timestamps = requestTimestamps.computeIfAbsent(clientIp, k -> new Long[MAX_REQUESTS]);

        // Shift timestamps and add new one
        for (int i = timestamps.length - 1; i > 0; i--) {
            timestamps[i] = timestamps[i - 1];
        }
        timestamps[0] = now;

        // Check if oldest request is within time window
        if (timestamps[timestamps.length - 1] != null && 
            now - timestamps[timestamps.length - 1] < TIME_WINDOW_MS) {
            return false; // Rate limit exceeded
        }

        return true;
    }
}
