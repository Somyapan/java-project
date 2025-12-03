package com.company.project.api;

import com.company.project.entity.User;
import com.company.project.repository.UserRepository;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

import java.util.HashMap;
import java.util.Map;

import static io.restassured.RestAssured.*;
import static org.hamcrest.Matchers.*;

/**
 * API Functional Tests using RestAssured
 * Tests REST endpoints for authentication and user management
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@DisplayName("API Functional Tests")
class ApiTest {

    @LocalServerPort
    private int port;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private static String authToken;
    private static String refreshToken;

    @BeforeEach
    void setUp() {
        RestAssured.port = port;
        RestAssured.baseURI = "http://localhost";
        
        userRepository.deleteAll();
        
        // Create test user
        User testUser = new User();
        testUser.setUsername("apitest");
        testUser.setEmail("apitest@example.com");
        testUser.setPassword(passwordEncoder.encode("TestPass123!"));
        testUser.setEnabled(true);
        testUser.setRole("USER");
        userRepository.save(testUser);
    }

    @Test
    @Order(1)
    @DisplayName("POST /api/auth/login - Should authenticate user")
    void shouldAuthenticateUser() {
        Map<String, String> credentials = new HashMap<>();
        credentials.put("username", "apitest");
        credentials.put("password", "TestPass123!");

        given()
            .contentType(ContentType.JSON)
            .body(credentials)
        .when()
            .post("/api/auth/login")
        .then()
            .statusCode(200)
            .body("accessToken", notNullValue())
            .body("refreshToken", notNullValue())
            .body("tokenType", equalTo("Bearer"))
            .body("username", equalTo("apitest"));
    }

    @Test
    @Order(2)
    @DisplayName("POST /api/auth/register - Should create new user")
    void shouldRegisterNewUser() {
        Map<String, String> registerData = new HashMap<>();
        registerData.put("username", "newuser");
        registerData.put("email", "newuser@test.com");
        registerData.put("password", "SecurePass123!");
        registerData.put("country", "United States");
        registerData.put("state", "California");
        registerData.put("city", "San Francisco");

        given()
            .contentType(ContentType.JSON)
            .body(registerData)
        .when()
            .post("/api/auth/register")
        .then()
            .statusCode(201)
            .body("username", equalTo("newuser"))
            .body("email", equalTo("newuser@test.com"));
    }

    @Test
    @Order(3)
    @DisplayName("POST /api/auth/register - Should reject duplicate username")
    void shouldRejectDuplicateUsername() {
        Map<String, String> registerData = new HashMap<>();
        registerData.put("username", "apitest"); // Already exists
        registerData.put("email", "different@test.com");
        registerData.put("password", "SecurePass123!");

        given()
            .contentType(ContentType.JSON)
            .body(registerData)
        .when()
            .post("/api/auth/register")
        .then()
            .statusCode(anyOf(is(400), is(409)));
    }

    @Test
    @Order(4)
    @DisplayName("GET /api/users/me - Should return current user with valid token")
    void shouldGetCurrentUserWithToken() {
        // First login to get token
        Map<String, String> credentials = new HashMap<>();
        credentials.put("username", "apitest");
        credentials.put("password", "TestPass123!");

        authToken = given()
            .contentType(ContentType.JSON)
            .body(credentials)
        .when()
            .post("/api/auth/login")
        .then()
            .extract()
            .path("accessToken");

        // Then access protected endpoint
        given()
            .header("Authorization", "Bearer " + authToken)
        .when()
            .get("/api/users/me")
        .then()
            .statusCode(200)
            .body("username", equalTo("apitest"))
            .body("email", equalTo("apitest@example.com"));
    }

    @Test
    @Order(5)
    @DisplayName("GET /api/users/me - Should reject request without token")
    void shouldRejectRequestWithoutToken() {
        given()
        .when()
            .get("/api/users/me")
        .then()
            .statusCode(anyOf(is(401), is(403)));
    }

    @Test
    @Order(6)
    @DisplayName("POST /api/food - Should create food entry with authentication")
    void shouldCreateFoodEntry() {
        // Login first
        Map<String, String> credentials = new HashMap<>();
        credentials.put("username", "apitest");
        credentials.put("password", "TestPass123!");

        authToken = given()
            .contentType(ContentType.JSON)
            .body(credentials)
        .when()
            .post("/api/auth/login")
        .then()
            .extract()
            .path("accessToken");

        // Create food entry
        Map<String, Object> foodData = new HashMap<>();
        foodData.put("name", "Pizza");
        foodData.put("description", "Delicious pizza");
        foodData.put("country", "Italy");
        foodData.put("city", "Rome");
        foodData.put("street", "Via Roma 123");

        given()
            .header("Authorization", "Bearer " + authToken)
            .contentType(ContentType.JSON)
            .body(foodData)
        .when()
            .post("/api/food")
        .then()
            .statusCode(anyOf(is(200), is(201)))
            .body("name", equalTo("Pizza"));
    }

    @Test
    @Order(7)
    @DisplayName("GET /api/food - Should retrieve all food entries")
    void shouldRetrieveAllFoodEntries() {
        given()
        .when()
            .get("/api/food")
        .then()
            .statusCode(200)
            .body("$", notNullValue());
    }

    @Test
    @Order(8)
    @DisplayName("API Response Time - Should respond within 2 seconds")
    void shouldRespondQuickly() {
        given()
        .when()
            .get("/api/health")
        .then()
            .statusCode(anyOf(is(200), is(404)))
            .time(lessThan(2000L));
    }

    @Test
    @Order(9)
    @DisplayName("API Headers - Should include security headers")
    void shouldIncludeSecurityHeaders() {
        given()
        .when()
            .get("/api/health")
        .then()
            .header("X-Content-Type-Options", notNullValue())
            .header("X-Frame-Options", notNullValue());
    }

    @Test
    @Order(10)
    @DisplayName("Error Handling - Should return proper error format")
    void shouldReturnProperErrorFormat() {
        given()
        .when()
            .get("/api/nonexistent")
        .then()
            .statusCode(404)
            .contentType(ContentType.JSON);
    }
}
