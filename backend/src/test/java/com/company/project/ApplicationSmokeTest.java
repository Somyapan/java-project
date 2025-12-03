package com.company.project;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * Smoke Test - Validates application context loads successfully
 * This is the fastest test to verify build stability
 */
@SpringBootTest
@ActiveProfiles("test")
class ApplicationSmokeTest {

    @Test
    void contextLoads() {
        // If the application context loads successfully, this test passes
        // This verifies that all beans are wired correctly
    }
}
