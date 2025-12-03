package com.company.project.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.builders.AuthenticationManagerBuilder;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Security Configuration - Java 23 Enhanced
 * Supports both traditional form-based authentication and JWT for REST APIs
 */
@Configuration
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthFilter;
    private final JwtAuthenticationEntryPoint jwtAuthEntryPoint;

    public SecurityConfig(JwtAuthenticationFilter jwtAuthFilter, 
                          JwtAuthenticationEntryPoint jwtAuthEntryPoint) {
        this.jwtAuthFilter = jwtAuthFilter;
        this.jwtAuthEntryPoint = jwtAuthEntryPoint;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            // CSRF protection - disable for API endpoints, enable for web forms
            .csrf(csrf -> csrf
                .ignoringRequestMatchers("/api/**", "/actuator/**") // Disable CSRF for REST API
            )
            .cors(Customizer.withDefaults())

            // Authorization rules
            .authorizeHttpRequests(auth -> auth
                // Public endpoints
                .requestMatchers("/", "/index.html", "/login", "/register", "/landing",
                                 "/css/**", "/js/**", "/images/**",
                                 "/api/auth/**", "/actuator/health", "/actuator/prometheus").permitAll()

                // API endpoints require authentication
                .requestMatchers("/api/**").authenticated()

                // Authenticated endpoints
                .requestMatchers("/dashboard", "/food", "/food/**",
                                 "/user", "/user/**", "/settings", "/media/**").authenticated()

                // Admin-only endpoints
                .requestMatchers("/admin/**").hasRole("ADMIN")

                // Allow other requests
                .anyRequest().permitAll()
            )

            // Login configuration
            .formLogin(form -> form
                .loginPage("/login")
                .loginProcessingUrl("/login")
                .defaultSuccessUrl("/dashboard", true)
                .failureUrl("/login?error")
                .permitAll()
            )

            // Logout configuration
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/login?logout")
                .invalidateHttpSession(true)
                .deleteCookies("JSESSIONID", "refresh_token")
                .clearAuthentication(true)
                .permitAll()
            )

            // HTTP Basic (for testing)
            .httpBasic(Customizer.withDefaults())

            // Add JWT filter before UsernamePasswordAuthenticationFilter
            .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class)

            // Security headers (using non-deprecated methods)
            .headers(headers -> {
                headers.frameOptions(frame -> frame.sameOrigin());
                headers.httpStrictTransportSecurity(hsts -> 
                    hsts.includeSubDomains(true).maxAgeInSeconds(31536000));
                headers.contentSecurityPolicy(csp -> 
                    csp.policyDirectives("default-src 'self'; " +
                        "script-src 'self' 'unsafe-inline' https://maps.googleapis.com https://cdn.jsdelivr.net; " +
                        "style-src 'self' 'unsafe-inline' https://cdnjs.cloudflare.com; " +
                        "img-src 'self' data: https: blob:; " +
                        "connect-src 'self' https://maps.googleapis.com;"));
                headers.referrerPolicy(ref -> 
                    ref.policy(org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy.NO_REFERRER));
                headers.xssProtection();
            })

            // Session management - Hybrid approach (sessions for web, stateless for API)
            .sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED)
                .sessionFixation().migrateSession()
                .maximumSessions(1)
                .maxSessionsPreventsLogin(false)
            )

            // Access denied handling
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint(jwtAuthEntryPoint)
                .accessDeniedPage("/access-denied")
            );

        return http.build();
    }

    // === Explicit AuthenticationManager bean ===
    @Bean
    public AuthenticationManager authenticationManager(HttpSecurity http, 
                                                       UserDetailsService userDetailsService,
                                                       PasswordEncoder passwordEncoder) throws Exception {
        AuthenticationManagerBuilder auth = http.getSharedObject(AuthenticationManagerBuilder.class);
        auth.userDetailsService(userDetailsService)
            .passwordEncoder(passwordEncoder);
        return auth.build();
    }

    // === PasswordEncoder bean (BCrypt) ===
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
