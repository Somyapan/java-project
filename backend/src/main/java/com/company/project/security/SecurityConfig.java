package com.company.project.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            // CSRF protection enabled (required for Thymeleaf forms with _csrf token)
            .csrf(Customizer.withDefaults())

            // Authorization rules
            .authorizeHttpRequests(auth -> auth
                // Public endpoints and static assets
                .requestMatchers("/", "/index.html", "/login", "/register",
                                 "/css/**", "/js/**", "/images/**").permitAll()

                // Authenticated pages
                .requestMatchers("/dashboard", "/food", "/food/**",
                                 "/user", "/user/**", "/settings").authenticated()

                // Admin-only routes
                .requestMatchers("/admin/**").hasRole("ADMIN")

                // Anything else permitted (adjust if needed)
                .anyRequest().permitAll()
            )

            // Custom login page
            .formLogin(form -> form
                .loginPage("/login")
                .defaultSuccessUrl("/dashboard", true)
                .failureUrl("/login?error")
                .permitAll()
            )

            // Custom logout handling
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/logout-success") // friendly goodbye page
                .invalidateHttpSession(true)
                .deleteCookies("JSESSIONID")
                .permitAll()
            )

            // HTTP Basic (optional, useful for API testing)
            .httpBasic(Customizer.withDefaults())

            // Session management
            .sessionManagement(session -> session
                .sessionFixation().migrateSession()
                .maximumSessions(1) // limit concurrent sessions per user
                .maxSessionsPreventsLogin(false)
            )

            // Access denied handling
            .exceptionHandling(ex -> ex
                .accessDeniedPage("/access-denied")
            );

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
