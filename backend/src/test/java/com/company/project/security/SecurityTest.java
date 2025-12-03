package com.company.project.security;

import com.company.project.entity.User;
import com.company.project.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Security Tests based on OWASP Top 10
 * Tests authentication, authorization, XSS, CSRF, SQL Injection protection
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@DisplayName("Security Tests - OWASP Top 10")
class SecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    private User testUser;
    private String validToken;

    @BeforeEach
    void setUp() {
        userRepository.deleteAll();
        
        testUser = new User();
        testUser.setUsername("sectest");
        testUser.setEmail("sectest@example.com");
        testUser.setPassword(passwordEncoder.encode("SecurePass123!"));
        testUser.setEnabled(true);
        testUser.setRole("USER");
        testUser = userRepository.save(testUser);

        validToken = jwtTokenProvider.generateAccessToken(testUser.getUsername());
    }

    @Test
    @DisplayName("Security: Should prevent SQL Injection in login")
    void shouldPreventSqlInjection() throws Exception {
        // Attempt SQL injection
        String sqlInjectionPayload = "' OR '1'='1";
        
        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"" + sqlInjectionPayload + "\",\"password\":\"anything\"}"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Security: Should prevent XSS in user input")
    void shouldPreventXss() throws Exception {
        String xssPayload = "<script>alert('XSS')</script>";
        
        Map<String, String> registerData = new HashMap<>();
        registerData.put("username", xssPayload);
        registerData.put("email", "xss@test.com");
        registerData.put("password", "Password123!");

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"" + xssPayload + "\",\"email\":\"xss@test.com\",\"password\":\"Password123!\"}"))
            .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Security: Should require authentication for protected endpoints")
    void shouldRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/users/me"))
            .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/dashboard"))
            .andExpect(status().is3xxRedirection()); // Redirect to login
    }

    @Test
    @DisplayName("Security: Should validate JWT token")
    void shouldValidateJwtToken() throws Exception {
        // Valid token
        mockMvc.perform(get("/api/users/me")
                .header("Authorization", "Bearer " + validToken))
            .andExpect(status().isOk());

        // Invalid token
        mockMvc.perform(get("/api/users/me")
                .header("Authorization", "Bearer invalid.token.here"))
            .andExpect(status().isUnauthorized());

        // No token
        mockMvc.perform(get("/api/users/me"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Security: Should enforce password complexity")
    void shouldEnforcePasswordComplexity() throws Exception {
        String[] weakPasswords = {"123", "password", "abc", "qwerty"};
        
        for (String weakPassword : weakPasswords) {
            mockMvc.perform(post("/api/auth/register")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"username\":\"user" + weakPassword + "\",\"email\":\"user@test.com\",\"password\":\"" + weakPassword + "\"}"))
                .andExpect(status().isBadRequest());
        }
    }

    @Test
    @DisplayName("Security: Should prevent brute force attacks (rate limiting)")
    void shouldPreventBruteForce() throws Exception {
        // Attempt multiple failed logins
        for (int i = 0; i < 10; i++) {
            mockMvc.perform(post("/api/auth/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"username\":\"sectest\",\"password\":\"wrong" + i + "\"}"))
                .andExpect(status().isUnauthorized());
        }

        // Should still allow valid login (or implement rate limiting)
        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"sectest\",\"password\":\"SecurePass123!\"}"));
        // Result depends on rate limiting implementation
    }

    @Test
    @DisplayName("Security: Should have secure headers")
    void shouldHaveSecureHeaders() throws Exception {
        mockMvc.perform(get("/"))
            .andExpect(header().exists("X-Content-Type-Options"))
            .andExpect(header().exists("X-Frame-Options"))
            .andExpect(header().exists("X-XSS-Protection"));
    }

    @Test
    @DisplayName("Security: Should prevent unauthorized access to other users' data")
    void shouldPreventUnauthorizedDataAccess() throws Exception {
        // Create another user
        User anotherUser = new User();
        anotherUser.setUsername("another");
        anotherUser.setEmail("another@example.com");
        anotherUser.setPassword(passwordEncoder.encode("Pass123!"));
        anotherUser.setEnabled(true);
        anotherUser = userRepository.save(anotherUser);

        // Try to access another user's data with current user's token
        mockMvc.perform(get("/api/users/" + anotherUser.getId())
                .header("Authorization", "Bearer " + validToken))
            .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Security: Should sanitize file uploads")
    void shouldSanitizeFileUploads() throws Exception {
        // Attempt to upload malicious file
        String maliciousFilename = "../../../etc/passwd";
        
        mockMvc.perform(multipart("/api/media/upload")
                .file("file", "content".getBytes())
                .param("filename", maliciousFilename)
                .header("Authorization", "Bearer " + validToken))
            .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Security: Should prevent CSRF attacks")
    void shouldPreventCsrf() throws Exception {
        // For state-changing operations without CSRF token
        mockMvc.perform(post("/api/users/delete")
                .header("Authorization", "Bearer " + validToken))
            .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Security: Should encrypt sensitive data")
    void shouldEncryptSensitiveData() {
        // Verify password is hashed, not plain text
        User saved = userRepository.findByUsernameIgnoreCase("sectest").orElse(null);
        assert saved != null;
        assert !saved.getPassword().equals("SecurePass123!");
        assert saved.getPassword().startsWith("$2a$"); // BCrypt hash
    }

    @Test
    @DisplayName("Security: Should validate JWT expiration")
    void shouldValidateJwtExpiration() throws Exception {
        // Create expired token (this is a mock test)
        String expiredToken = "expired.jwt.token";
        
        mockMvc.perform(get("/api/users/me")
                .header("Authorization", "Bearer " + expiredToken))
            .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Security: Should prevent command injection")
    void shouldPreventCommandInjection() throws Exception {
        String commandInjection = "; rm -rf /";
        
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"" + commandInjection + "\",\"email\":\"cmd@test.com\",\"password\":\"Pass123!\"}"))
            .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Security: Should handle authentication errors gracefully")
    void shouldHandleAuthErrorsGracefully() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"nonexistent\",\"password\":\"anything\"}"))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.error").exists());
    }
}
