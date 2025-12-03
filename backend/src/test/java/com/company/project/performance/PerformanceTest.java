package com.company.project.performance;

import com.company.project.entity.User;
import com.company.project.repository.UserRepository;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Performance Tests
 * Tests load, stress, response times, and concurrent access
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("Performance Tests")
class PerformanceTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void setUp() {
        userRepository.deleteAll();
    }

    @Test
    @DisplayName("Performance: Login response time should be under 500ms")
    void loginShouldBeQuick() throws Exception {
        // Setup
        User user = new User();
        user.setUsername("perftest");
        user.setEmail("perftest@example.com");
        user.setPassword(passwordEncoder.encode("Pass123!"));
        user.setEnabled(true);
        userRepository.save(user);

        // Measure
        long startTime = System.currentTimeMillis();
        
        mockMvc.perform(post("/api/auth/login")
                .contentType("application/json")
                .content("{\"username\":\"perftest\",\"password\":\"Pass123!\"}"))
            .andExpect(status().isOk());
        
        long duration = System.currentTimeMillis() - startTime;

        // Assert
        assertThat(duration).isLessThan(500L);
    }

    @Test
    @DisplayName("Performance: Should handle bulk user creation")
    @Transactional
    void shouldHandleBulkUserCreation() {
        // Given
        int userCount = 100;
        List<User> users = new ArrayList<>();

        // When
        long startTime = System.currentTimeMillis();
        
        for (int i = 0; i < userCount; i++) {
            User user = new User();
            user.setUsername("bulk" + i);
            user.setEmail("bulk" + i + "@example.com");
            user.setPassword(passwordEncoder.encode("Pass123!"));
            user.setEnabled(true);
            users.add(user);
        }
        
        userRepository.saveAll(users);
        long duration = System.currentTimeMillis() - startTime;

        // Then
        assertThat(userRepository.count()).isEqualTo(userCount);
        assertThat(duration).isLessThan(5000L); // Should complete in under 5 seconds
    }

    @Test
    @DisplayName("Performance: Should handle concurrent read requests")
    void shouldHandleConcurrentReads() throws InterruptedException {
        // Given
        User user = new User();
        user.setUsername("concurrent");
        user.setEmail("concurrent@example.com");
        user.setPassword(passwordEncoder.encode("Pass123!"));
        user.setEnabled(true);
        userRepository.save(user);

        int threadCount = 50;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount);
        List<Future<Long>> futures = new ArrayList<>();

        // When
        for (int i = 0; i < threadCount; i++) {
            Future<Long> future = executor.submit(() -> {
                try {
                    long start = System.currentTimeMillis();
                    userRepository.findByUsernameIgnoreCase("concurrent");
                    return System.currentTimeMillis() - start;
                } finally {
                    latch.countDown();
                }
            });
            futures.add(future);
        }

        latch.await(10, TimeUnit.SECONDS);
        executor.shutdown();

        // Then
        for (Future<Long> future : futures) {
            try {
                Long duration = future.get();
                assertThat(duration).isLessThan(1000L);
            } catch (ExecutionException e) {
                fail("Concurrent read failed: " + e.getMessage());
            }
        }
    }

    @Test
    @DisplayName("Performance: Database query should be efficient")
    void databaseQueryShouldBeEfficient() {
        // Given - Create 500 users
        List<User> users = new ArrayList<>();
        for (int i = 0; i < 500; i++) {
            User user = new User();
            user.setUsername("query" + i);
            user.setEmail("query" + i + "@example.com");
            user.setPassword("encoded");
            users.add(user);
        }
        userRepository.saveAll(users);

        // When - Measure query time
        long startTime = System.currentTimeMillis();
        List<User> found = userRepository.findAll();
        long duration = System.currentTimeMillis() - startTime;

        // Then
        assertThat(found).hasSize(500);
        assertThat(duration).isLessThan(1000L); // Should retrieve 500 users in under 1 second
    }

    @Test
    @DisplayName("Performance: API endpoint response under load")
    void apiShouldRespondUnderLoad() throws Exception {
        // Setup
        User user = new User();
        user.setUsername("loadtest");
        user.setEmail("loadtest@example.com");
        user.setPassword(passwordEncoder.encode("Pass123!"));
        user.setEnabled(true);
        userRepository.save(user);

        // Test
        int requestCount = 100;
        List<Long> responseTimes = new ArrayList<>();

        for (int i = 0; i < requestCount; i++) {
            long startTime = System.nanoTime();
            
            mockMvc.perform(get("/api/users/search")
                    .param("username", "loadtest"))
                .andExpect(status().isOk());
            
            long duration = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startTime);
            responseTimes.add(duration);
        }

        // Calculate average
        double avgResponseTime = responseTimes.stream()
            .mapToLong(Long::longValue)
            .average()
            .orElse(0);

        // Assert
        assertThat(avgResponseTime).isLessThan(200.0); // Average under 200ms
    }

    @Test
    @DisplayName("Performance: Memory usage should be reasonable")
    void memoryShouldBeReasonable() {
        // Measure memory before
        Runtime runtime = Runtime.getRuntime();
        runtime.gc();
        long memoryBefore = runtime.totalMemory() - runtime.freeMemory();

        // Perform operations
        List<User> users = new ArrayList<>();
        for (int i = 0; i < 1000; i++) {
            User user = new User();
            user.setUsername("mem" + i);
            user.setEmail("mem" + i + "@example.com");
            user.setPassword("pass");
            users.add(user);
        }

        // Measure memory after
        long memoryAfter = runtime.totalMemory() - runtime.freeMemory();
        long memoryUsed = memoryAfter - memoryBefore;

        // Assert - Should not exceed 50MB for 1000 user objects
        assertThat(memoryUsed).isLessThan(50 * 1024 * 1024L);
    }

    @Test
    @DisplayName("Performance: Stress test with concurrent writes")
    void shouldHandleConcurrentWrites() throws InterruptedException {
        int threadCount = 20;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount);
        List<Future<Boolean>> futures = new ArrayList<>();

        // When
        for (int i = 0; i < threadCount; i++) {
            int finalI = i;
            Future<Boolean> future = executor.submit(() -> {
                try {
                    User user = new User();
                    user.setUsername("stress" + finalI);
                    user.setEmail("stress" + finalI + "@example.com");
                    user.setPassword("pass");
                    userRepository.save(user);
                    return true;
                } catch (Exception e) {
                    return false;
                } finally {
                    latch.countDown();
                }
            });
            futures.add(future);
        }

        latch.await(15, TimeUnit.SECONDS);
        executor.shutdown();

        // Then
        long successCount = futures.stream()
            .map(f -> {
                try {
                    return f.get();
                } catch (Exception e) {
                    return false;
                }
            })
            .filter(success -> success)
            .count();

        assertThat(successCount).isEqualTo(threadCount);
        assertThat(userRepository.count()).isEqualTo(threadCount);
    }

    @Test
    @DisplayName("Performance: Endurance test - sustained load")
    void shouldHandleSustainedLoad() {
        // Simulate sustained load over time
        long testDuration = 5000; // 5 seconds
        long startTime = System.currentTimeMillis();
        int operationCount = 0;

        while (System.currentTimeMillis() - startTime < testDuration) {
            User user = new User();
            user.setUsername("endurance" + operationCount);
            user.setEmail("endurance" + operationCount + "@example.com");
            user.setPassword("pass");
            userRepository.save(user);
            operationCount++;
        }

        // Should handle at least 100 operations in 5 seconds
        assertThat(operationCount).isGreaterThan(100);
    }
}
