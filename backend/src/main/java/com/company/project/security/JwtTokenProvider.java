package com.company.project.security;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.stream.Collectors;

/**
 * JWT Token Provider - Leveraging Java 23 features
 * Uses modern switch expressions and enhanced type inference
 */
@Component
public class JwtTokenProvider {

    private final SecretKey jwtSecret;
    private final int jwtExpirationMinutes;
    private final int refreshExpirationDays;

    public JwtTokenProvider(
            @Value("${jwt.secret:your-256-bit-secret-key-change-this-in-production-minimum-32-chars}") String secret,
            @Value("${jwt.expiration-minutes:15}") int expirationMinutes,
            @Value("${jwt.refresh-expiration-days:30}") int refreshDays) {
        
        // Ensure secret is at least 256 bits for HS256
        byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length < 32) {
            throw new IllegalArgumentException("JWT secret must be at least 256 bits (32 characters)");
        }
        
        this.jwtSecret = Keys.hmacShaKeyFor(keyBytes);
        this.jwtExpirationMinutes = expirationMinutes;
        this.refreshExpirationDays = refreshDays;
    }

    /**
     * Generate short-lived access token (15 minutes)
     * Uses Java 23 pattern matching for instanceof
     */
    public String generateAccessToken(Authentication authentication) {
        var userPrincipal = (org.springframework.security.core.userdetails.User) authentication.getPrincipal();
        
        Instant now = Instant.now();
        Instant expiryDate = now.plus(jwtExpirationMinutes, ChronoUnit.MINUTES);

        String roles = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.joining(","));

        return Jwts.builder()
                .subject(userPrincipal.getUsername())
                .claim("roles", roles)
                .claim("type", "access")
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiryDate))
                .signWith(jwtSecret)
                .compact();
    }

    /**
     * Generate long-lived refresh token (30 days)
     */
    public String generateRefreshToken(String username) {
        Instant now = Instant.now();
        Instant expiryDate = now.plus(refreshExpirationDays, ChronoUnit.DAYS);

        return Jwts.builder()
                .subject(username)
                .claim("type", "refresh")
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiryDate))
                .signWith(jwtSecret)
                .compact();
    }

    /**
     * Extract username from JWT token
     */
    public String getUsernameFromToken(String token) {
        return Jwts.parser()
                .verifyWith(jwtSecret)
                .build()
                .parseSignedClaims(token)
                .getPayload()
                .getSubject();
    }

    /**
     * Get token type (access/refresh)
     */
    public String getTokenType(String token) {
        return Jwts.parser()
                .verifyWith(jwtSecret)
                .build()
                .parseSignedClaims(token)
                .getPayload()
                .get("type", String.class);
    }

    /**
     * Validate JWT token - Uses Java 23 switch pattern matching
     */
    public boolean validateToken(String token) {
        try {
            Jwts.parser()
                    .verifyWith(jwtSecret)
                    .build()
                    .parseSignedClaims(token);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            // Java 23 enhanced switch expression for error handling
            String errorType = switch (e) {
                case ExpiredJwtException __ -> "Token expired";
                case UnsupportedJwtException __ -> "Unsupported token";
                case MalformedJwtException __ -> "Malformed token";
                case io.jsonwebtoken.security.SignatureException __ -> "Invalid signature";
                case IllegalArgumentException __ -> "Invalid token";
                default -> "Token validation error";
            };
            
            System.err.println("JWT Validation Error: " + errorType + " - " + e.getMessage());
            return false;
        }
    }

    /**
     * Get refresh token expiry instant
     */
    public Instant getRefreshTokenExpiry() {
        return Instant.now().plus(refreshExpirationDays, ChronoUnit.DAYS);
    }

    /**
     * Get access token expiry instant
     */
    public Instant getAccessTokenExpiry() {
        return Instant.now().plus(jwtExpirationMinutes, ChronoUnit.MINUTES);
    }
}
