package com.company.project.testutil;

import com.company.project.entity.Food;
import com.company.project.entity.Media;
import com.company.project.entity.User;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Test Data Builder Utility
 * Provides reusable methods to create test entities with valid data
 */
public class TestDataBuilder {

    public static User createValidUser(String username) {
        User user = new User();
        user.setUsername(username);
        user.setEmail(username + "@example.com");
        user.setPassword("$2a$10$hashedPassword"); // BCrypt hash
        user.setEnabled(true);
        user.setRole("USER");
        user.setCountry("United States");
        user.setState("California");
        user.setCity("Los Angeles");
        user.setCreatedAt(LocalDateTime.now());
        return user;
    }

    public static User createAdminUser(String username) {
        User user = createValidUser(username);
        user.setRole("ADMIN");
        return user;
    }

    public static Food createValidFood(User owner) {
        Food food = new Food();
        food.setName("Test Food");
        food.setDescription("Delicious test food");
        food.setUser(owner);
        food.setCountry("Italy");
        food.setState("Lazio");
        food.setCity("Rome");
        food.setStreet("Via Roma 123");
        food.setCreatedAt(LocalDateTime.now());
        return food;
    }

    public static Media createValidMedia(User owner, Food food) {
        Media media = new Media();
        media.setFileName("test-image.jpg");
        media.setFilePath("/uploads/test-image.jpg");
        media.setFileSize(1024L);
        media.setMimeType("image/jpeg");
        media.setUser(owner);
        media.setFood(food);
        media.setUploadedAt(LocalDateTime.now());
        return media;
    }

    public static List<User> createMultipleUsers(int count) {
        List<User> users = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            users.add(createValidUser("user" + i));
        }
        return users;
    }

    public static List<Food> createMultipleFoods(User owner, int count) {
        List<Food> foods = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            Food food = createValidFood(owner);
            food.setName("Food " + i);
            foods.add(food);
        }
        return foods;
    }

    public static User.UserBuilder userBuilder() {
        return User.builder()
            .username("testuser")
            .email("test@example.com")
            .password("$2a$10$hashedPassword")
            .enabled(true)
            .role("USER")
            .country("United States")
            .createdAt(LocalDateTime.now());
    }

    // Helper for creating invalid users for validation tests
    public static User createInvalidUser() {
        User user = new User();
        user.setUsername(""); // Invalid: empty username
        user.setEmail("invalid-email"); // Invalid format
        user.setPassword("123"); // Too short
        return user;
    }

    // Helper for JWT tokens in tests
    public static String createMockJwtToken(String username) {
        return "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiIiLCJpYXQiOjE3MDAwMDAwMDAsImV4cCI6OTk5OTk5OTk5OX0.mock-signature";
    }
}
