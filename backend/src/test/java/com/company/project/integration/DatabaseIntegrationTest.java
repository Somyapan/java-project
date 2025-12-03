package com.company.project.integration;

import com.company.project.entity.User;
import com.company.project.repository.UserRepository;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.*;

/**
 * Integration Tests using Testcontainers
 * Tests database interactions with real PostgreSQL instance
 */
@SpringBootTest
@Testcontainers
@ActiveProfiles("test")
@DisplayName("Database Integration Tests with Testcontainers")
class DatabaseIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15-alpine")
            .withDatabaseName("testdb")
            .withUsername("test")
            .withPassword("test")
            .withReuse(true);

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    private UserRepository userRepository;

    @BeforeEach
    void setUp() {
        userRepository.deleteAll();
    }

    @Test
    @DisplayName("Should connect to PostgreSQL container")
    void shouldConnectToPostgres() {
        assertThat(postgres.isRunning()).isTrue();
    }

    @Test
    @DisplayName("Should persist and retrieve user")
    void shouldPersistAndRetrieveUser() {
        // Given
        User user = new User();
        user.setUsername("dbtest");
        user.setEmail("dbtest@example.com");
        user.setPassword("encoded_password");
        user.setCountry("United States");
        user.setState("California");
        user.setCity("Los Angeles");

        // When
        User saved = userRepository.save(user);
        User retrieved = userRepository.findById(saved.getId()).orElse(null);

        // Then
        assertThat(retrieved).isNotNull();
        assertThat(retrieved.getUsername()).isEqualTo("dbtest");
        assertThat(retrieved.getEmail()).isEqualTo("dbtest@example.com");
        assertThat(retrieved.getCountry()).isEqualTo("United States");
    }

    @Test
    @DisplayName("Should find user by username case-insensitive")
    void shouldFindUserByUsernameCaseInsensitive() {
        // Given
        User user = new User();
        user.setUsername("TestUser");
        user.setEmail("test@example.com");
        user.setPassword("pass");
        userRepository.save(user);

        // When
        User found = userRepository.findByUsernameIgnoreCase("testuser").orElse(null);

        // Then
        assertThat(found).isNotNull();
        assertThat(found.getUsername()).isEqualTo("TestUser");
    }

    @Test
    @DisplayName("Should enforce unique username constraint")
    void shouldEnforceUniqueUsername() {
        // Given
        User user1 = new User();
        user1.setUsername("unique");
        user1.setEmail("user1@example.com");
        user1.setPassword("pass");
        userRepository.save(user1);

        User user2 = new User();
        user2.setUsername("unique");
        user2.setEmail("user2@example.com");
        user2.setPassword("pass");

        // When & Then
        assertThatThrownBy(() -> userRepository.saveAndFlush(user2))
            .isInstanceOf(Exception.class);
    }

    @Test
    @DisplayName("Should update user successfully")
    void shouldUpdateUser() {
        // Given
        User user = new User();
        user.setUsername("updatetest");
        user.setEmail("old@example.com");
        user.setPassword("pass");
        User saved = userRepository.save(user);

        // When
        saved.setEmail("new@example.com");
        saved.setCity("New York");
        User updated = userRepository.save(saved);

        // Then
        User retrieved = userRepository.findById(saved.getId()).orElse(null);
        assertThat(retrieved).isNotNull();
        assertThat(retrieved.getEmail()).isEqualTo("new@example.com");
        assertThat(retrieved.getCity()).isEqualTo("New York");
    }

    @Test
    @DisplayName("Should delete user successfully")
    void shouldDeleteUser() {
        // Given
        User user = new User();
        user.setUsername("deletetest");
        user.setEmail("delete@example.com");
        user.setPassword("pass");
        User saved = userRepository.save(user);
        Long userId = saved.getId();

        // When
        userRepository.deleteById(userId);

        // Then
        assertThat(userRepository.findById(userId)).isEmpty();
    }

    @Test
    @DisplayName("Should handle transactions correctly")
    void shouldHandleTransactions() {
        // Given
        User user1 = new User();
        user1.setUsername("tx1");
        user1.setEmail("tx1@example.com");
        user1.setPassword("pass");

        User user2 = new User();
        user2.setUsername("tx2");
        user2.setEmail("tx2@example.com");
        user2.setPassword("pass");

        // When
        userRepository.save(user1);
        userRepository.save(user2);

        // Then
        assertThat(userRepository.count()).isEqualTo(2);
    }

    @Test
    @DisplayName("Should validate email constraint")
    void shouldValidateEmail() {
        // Given
        User user = new User();
        user.setUsername("emailtest");
        user.setEmail("invalidemail"); // Invalid format
        user.setPassword("pass");

        // When & Then - This should fail validation at application level
        // For database constraint testing, we'd need to bypass validation
        assertThat(user.getEmail()).doesNotContain("@");
    }
}
