package com.company.project.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.*;

/**
 * Configuration Tests
 * Tests application properties, profiles, and environment variables
 */
@SpringBootTest
@ActiveProfiles("test")
@DisplayName("Configuration Tests")
class ConfigurationTest {

    @Autowired
    private Environment environment;

    @Value("${spring.datasource.url}")
    private String datasourceUrl;

    @Value("${jwt.secret}")
    private String jwtSecret;

    @Value("${upload.path}")
    private String uploadPath;

    @Test
    @DisplayName("Config: Test profile should be active")
    void testProfileActive() {
        String[] activeProfiles = environment.getActiveProfiles();
        assertThat(activeProfiles).contains("test");
    }

    @Test
    @DisplayName("Config: Database URL configured correctly")
    void databaseUrlConfigured() {
        assertThat(datasourceUrl).isNotNull();
        assertThat(datasourceUrl).contains("jdbc");
    }

    @Test
    @DisplayName("Config: JWT secret configured")
    void jwtSecretConfigured() {
        assertThat(jwtSecret).isNotNull();
        assertThat(jwtSecret).isNotEmpty();
        assertThat(jwtSecret).isNotEqualTo("changeme");
    }

    @Test
    @DisplayName("Config: Upload path configured")
    void uploadPathConfigured() {
        assertThat(uploadPath).isNotNull();
        assertThat(uploadPath).isNotEmpty();
    }

    @Test
    @DisplayName("Config: Required properties exist")
    void requiredPropertiesExist() {
        assertThat(environment.getProperty("spring.jpa.hibernate.ddl-auto")).isNotNull();
        assertThat(environment.getProperty("spring.datasource.driver-class-name")).isNotNull();
    }

    @Test
    @DisplayName("Config: Test profile uses H2 database")
    void testProfileUsesH2() {
        assertThat(datasourceUrl).contains("h2");
    }

    @Test
    @DisplayName("Config: Logging level configured")
    void loggingConfigured() {
        String loggingLevel = environment.getProperty("logging.level.com.company.project");
        assertThat(loggingLevel).isNotNull();
    }

    @Test
    @DisplayName("Config: Application name set")
    void applicationNameSet() {
        String appName = environment.getProperty("spring.application.name");
        // May or may not be set, just verify no exception
        assertThat(appName).isNotNull();
    }
}
