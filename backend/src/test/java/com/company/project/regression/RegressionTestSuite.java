package com.company.project.regression;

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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Regression Test Suite
 * Validates all major business flows remain functional after updates
 * Run this suite before any production deployment
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@DisplayName("Regression Test Suite")
class RegressionTestSuite {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private String validToken;

    @BeforeEach
    void setUp() {
        userRepository.deleteAll();
        
        User testUser = new User();
        testUser.setUsername("regression");
        testUser.setEmail("regression@test.com");
        testUser.setPassword(passwordEncoder.encode("Regression123!"));
        testUser.setEnabled(true);
        testUser.setRole("USER");
        userRepository.save(testUser);
    }

    @Test
    @DisplayName("Regression: User Registration Still Works")
    void userRegistrationWorks() throws Exception {
        mockMvc.perform(post("/register")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .param("username", "newreg")
                .param("email", "newreg@test.com")
                .param("password", "NewReg123!"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/login?registered"));
    }

    @Test
    @DisplayName("Regression: User Login Still Works")
    void userLoginWorks() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"regression\",\"password\":\"Regression123!\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.accessToken").exists());
    }

    @Test
    @DisplayName("Regression: Protected Routes Require Authentication")
    void protectedRoutesRequireAuth() throws Exception {
        mockMvc.perform(get("/dashboard"))
            .andExpect(status().is3xxRedirection());

        mockMvc.perform(get("/api/users/me"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Regression: Password Validation Rules Applied")
    void passwordValidationWorks() throws Exception {
        mockMvc.perform(post("/register")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .param("username", "weakpass")
                .param("email", "weak@test.com")
                .param("password", "123"))
            .andExpect(status().isOk()) // Returns to form
            .andExpect(model().hasErrors());
    }

    @Test
    @DisplayName("Regression: Duplicate Username Prevention")
    void duplicateUsernameBlocked() throws Exception {
        mockMvc.perform(post("/register")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .param("username", "regression") // Already exists
                .param("email", "different@test.com")
                .param("password", "Pass123!"))
            .andExpect(status().isOk())
            .andExpect(model().attributeExists("error"));
    }

    @Test
    @DisplayName("Regression: Static Resources Accessible")
    void staticResourcesAccessible() throws Exception {
        mockMvc.perform(get("/css/style.css"))
            .andExpect(status().isOk());

        mockMvc.perform(get("/js/location-data.js"))
            .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Regression: Landing Page Loads")
    void landingPageLoads() throws Exception {
        mockMvc.perform(get("/"))
            .andExpect(status().isOk())
            .andExpect(view().name("landing"));
    }

    @Test
    @DisplayName("Regression: Login Page Loads")
    void loginPageLoads() throws Exception {
        mockMvc.perform(get("/login"))
            .andExpect(status().isOk())
            .andExpect(view().name("login"));
    }

    @Test
    @DisplayName("Regression: Registration Page Loads")
    void registrationPageLoads() throws Exception {
        mockMvc.perform(get("/register"))
            .andExpect(status().isOk())
            .andExpect(view().name("register"));
    }

    @Test
    @DisplayName("Regression: CSRF Protection Active")
    void csrfProtectionActive() throws Exception {
        mockMvc.perform(post("/register")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .param("username", "csrf")
                .param("password", "Pass123!"))
            .andExpect(status().isForbidden()); // Without CSRF token
    }

    @Test
    @DisplayName("Regression: Security Headers Present")
    void securityHeadersPresent() throws Exception {
        mockMvc.perform(get("/"))
            .andExpect(header().exists("X-Content-Type-Options"))
            .andExpect(header().exists("X-Frame-Options"));
    }

    @Test
    @DisplayName("Regression: Error Handling Works")
    void errorHandlingWorks() throws Exception {
        mockMvc.perform(get("/nonexistent-page"))
            .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Regression: API Returns JSON")
    void apiReturnsJson() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"invalid\",\"password\":\"invalid\"}"))
            .andExpect(content().contentType(MediaType.APPLICATION_JSON));
    }

    @Test
    @DisplayName("Regression: Database Connections Work")
    void databaseConnectionsWork() {
        // Implicitly tested by repository operations
        User user = userRepository.findByUsernameIgnoreCase("regression").orElse(null);
        assert user != null;
        assert user.getEmail().equals("regression@test.com");
    }

    @Test
    @DisplayName("Regression: Password Encoding Works")
    void passwordEncodingWorks() {
        User user = userRepository.findByUsernameIgnoreCase("regression").orElse(null);
        assert user != null;
        assert user.getPassword().startsWith("$2a$"); // BCrypt
        assert !user.getPassword().equals("Regression123!");
    }

    @Test
    @DisplayName("Regression: Location Data Loads")
    void locationDataLoads() throws Exception {
        mockMvc.perform(get("/data/cities.json"))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON));
    }

    @Test
    @DisplayName("Regression: Actuator Health Check Works")
    void actuatorHealthWorks() throws Exception {
        mockMvc.perform(get("/actuator/health"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    @DisplayName("Regression: All Core Endpoints Respond")
    void allCoreEndpointsRespond() throws Exception {
        // Public endpoints
        mockMvc.perform(get("/")).andExpect(status().isOk());
        mockMvc.perform(get("/login")).andExpect(status().isOk());
        mockMvc.perform(get("/register")).andExpect(status().isOk());
        
        // Protected endpoints redirect
        mockMvc.perform(get("/dashboard")).andExpect(status().is3xxRedirection());
        mockMvc.perform(get("/food")).andExpect(status().is3xxRedirection());
        mockMvc.perform(get("/settings")).andExpect(status().is3xxRedirection());
    }
}
