package com.company.project.e2e;

import com.company.project.entity.User;
import com.company.project.repository.UserRepository;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.ObjectMapper;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.assertj.core.api.Assertions.*;

/**
 * End-to-End Tests
 * Tests complete user workflows from registration to food submission
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@DisplayName("End-to-End User Journey Tests")
class E2ETest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private static String accessToken;
    private static Long userId;

    @BeforeEach
    void setUp() {
        if (userId == null) {
            userRepository.deleteAll();
        }
    }

    @Test
    @Order(1)
    @DisplayName("E2E: User Registration Flow")
    void completeRegistrationFlow() throws Exception {
        // Step 1: Access registration page
        mockMvc.perform(get("/register"))
            .andExpect(status().isOk())
            .andExpect(view().name("register"));

        // Step 2: Submit registration
        MvcResult result = mockMvc.perform(post("/register")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .param("username", "e2euser")
                .param("email", "e2e@example.com")
                .param("password", "E2EPass123!")
                .param("country", "United States")
                .param("state", "California")
                .param("city", "San Francisco"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/login?registered"))
            .andReturn();

        // Step 3: Verify user created in database
        User created = userRepository.findByUsernameIgnoreCase("e2euser").orElse(null);
        assertThat(created).isNotNull();
        assertThat(created.getEmail()).isEqualTo("e2e@example.com");
        assertThat(created.getCountry()).isEqualTo("United States");
        
        userId = created.getId();
    }

    @Test
    @Order(2)
    @DisplayName("E2E: User Login Flow")
    void completeLoginFlow() throws Exception {
        // Ensure user exists
        if (userRepository.findByUsernameIgnoreCase("e2euser").isEmpty()) {
            User user = new User();
            user.setUsername("e2euser");
            user.setEmail("e2e@example.com");
            user.setPassword(passwordEncoder.encode("E2EPass123!"));
            user.setEnabled(true);
            user.setRole("USER");
            userRepository.save(user);
        }

        // Step 1: Access login page
        mockMvc.perform(get("/login"))
            .andExpect(status().isOk())
            .andExpect(view().name("login"));

        // Step 2: Submit login via API
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"e2euser\",\"password\":\"E2EPass123!\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.accessToken").exists())
            .andExpect(jsonPath("$.username").value("e2euser"))
            .andReturn();

        // Extract token for subsequent requests
        String response = result.getResponse().getContentAsString();
        accessToken = objectMapper.readTree(response).get("accessToken").asText();
        
        assertThat(accessToken).isNotEmpty();
    }

    @Test
    @Order(3)
    @DisplayName("E2E: Access Dashboard After Login")
    void accessDashboardFlow() throws Exception {
        // Step 1: Access dashboard with authentication
        mockMvc.perform(get("/dashboard")
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isOk())
            .andExpect(view().name("dashboard"));
    }

    @Test
    @Order(4)
    @DisplayName("E2E: Submit Food Entry Flow")
    void completeFoodSubmissionFlow() throws Exception {
        // Ensure we have a token
        if (accessToken == null) {
            completeLoginFlow();
        }

        // Step 1: Access food submission page
        mockMvc.perform(get("/food")
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isOk())
            .andExpect(view().name("food"));

        // Step 2: Submit food entry
        mockMvc.perform(post("/api/food")
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{"
                    + "\"name\":\"Pizza Margherita\","
                    + "\"description\":\"Classic Italian pizza\","
                    + "\"country\":\"Italy\","
                    + "\"city\":\"Naples\","
                    + "\"street\":\"Via Roma 123\""
                    + "}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.name").value("Pizza Margherita"));

        // Step 3: Verify food entry in database
        // (Would require FoodRepository autowiring)
    }

    @Test
    @Order(5)
    @DisplayName("E2E: View User Profile Flow")
    void viewProfileFlow() throws Exception {
        // Step 1: Access user profile
        mockMvc.perform(get("/api/users/me")
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.username").value("e2euser"))
            .andExpect(jsonPath("$.email").value("e2e@example.com"));
    }

    @Test
    @Order(6)
    @DisplayName("E2E: Update User Settings Flow")
    void updateSettingsFlow() throws Exception {
        // Step 1: Access settings page
        mockMvc.perform(get("/settings")
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isOk())
            .andExpect(view().name("settings"));

        // Step 2: Update settings
        mockMvc.perform(put("/api/users/me")
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{"
                    + "\"email\":\"newemail@example.com\","
                    + "\"city\":\"Los Angeles\""
                    + "}"))
            .andExpect(status().isOk());

        // Step 3: Verify changes
        mockMvc.perform(get("/api/users/me")
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.email").value("newemail@example.com"))
            .andExpect(jsonPath("$.city").value("Los Angeles"));
    }

    @Test
    @Order(7)
    @DisplayName("E2E: Media Upload Flow")
    void mediaUploadFlow() throws Exception {
        // Step 1: Upload media file
        byte[] imageContent = "fake-image-content".getBytes();
        
        mockMvc.perform(multipart("/api/media/upload")
                .file("file", imageContent)
                .param("fileName", "test-image.jpg")
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.fileName").exists());
    }

    @Test
    @Order(8)
    @DisplayName("E2E: Search Functionality Flow")
    void searchFlow() throws Exception {
        // Step 1: Search for users
        mockMvc.perform(get("/api/users/search")
                .param("username", "e2e")
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$").isArray());

        // Step 2: Search for food
        mockMvc.perform(get("/api/food/search")
                .param("name", "Pizza")
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$").isArray());
    }

    @Test
    @Order(9)
    @DisplayName("E2E: Logout Flow")
    void logoutFlow() throws Exception {
        // Step 1: Logout
        mockMvc.perform(post("/api/auth/logout")
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isOk());

        // Step 2: Verify token is invalidated
        mockMvc.perform(get("/api/users/me")
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isUnauthorized());

        // Step 3: Verify redirect to login
        mockMvc.perform(get("/dashboard"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrlPattern("**/login**"));
    }

    @Test
    @Order(10)
    @DisplayName("E2E: Complete User Journey - Registration to Logout")
    void completeUserJourney() throws Exception {
        // Full workflow test
        String journeyUser = "journeyuser";
        
        // 1. Register
        mockMvc.perform(post("/register")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .param("username", journeyUser)
                .param("email", "journey@example.com")
                .param("password", "Journey123!"))
            .andExpect(status().is3xxRedirection());

        // 2. Login
        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"" + journeyUser + "\",\"password\":\"Journey123!\"}"))
            .andExpect(status().isOk())
            .andReturn();

        String token = objectMapper.readTree(loginResult.getResponse().getContentAsString())
            .get("accessToken").asText();

        // 3. Access protected resources
        mockMvc.perform(get("/dashboard")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk());

        // 4. Perform actions
        mockMvc.perform(post("/api/food")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Test Food\",\"country\":\"USA\"}"))
            .andExpect(status().isCreated());

        // 5. Logout
        mockMvc.perform(post("/api/auth/logout")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk());
    }
}
