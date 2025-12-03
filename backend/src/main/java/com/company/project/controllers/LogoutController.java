package com.company.project.controllers;

import com.company.project.repository.RefreshTokenRepository;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Controller handling secure logout with token revocation.
 * Implements OWASP best practices for session management.
 */
@Controller
public class LogoutController {

    private static final Logger logger = LoggerFactory.getLogger(LogoutController.class);

    @Autowired
    private RefreshTokenRepository refreshTokenRepo;

    /**
     * Custom logout endpoint that revokes all refresh tokens and clears cookies.
     * This ensures proper logout across all devices/tabs.
     */
    @PostMapping("/logout")
    public String logout(@AuthenticationPrincipal UserDetails principal,
                        HttpServletRequest request,
                        HttpServletResponse response) {
        
        if (principal != null) {
            String username = principal.getUsername();
            
            // Revoke all refresh tokens for this user in database
            int revokedCount = refreshTokenRepo.revokeAllByUsername(username);
            logger.info("Logout: Revoked {} refresh tokens for user: {}", revokedCount, username);
        }

        // Clear JSESSIONID cookie explicitly
        Cookie jsessionCookie = new Cookie("JSESSIONID", null);
        jsessionCookie.setPath("/");
        jsessionCookie.setMaxAge(0);
        jsessionCookie.setHttpOnly(true);
        jsessionCookie.setSecure(false); // Set true in production with HTTPS
        response.addCookie(jsessionCookie);

        // Clear any other custom cookies if present
        if (request.getCookies() != null) {
            for (Cookie cookie : request.getCookies()) {
                if (cookie.getName().startsWith("remember-me") || 
                    cookie.getName().equals("refresh_token")) {
                    Cookie clearCookie = new Cookie(cookie.getName(), null);
                    clearCookie.setPath("/");
                    clearCookie.setMaxAge(0);
                    clearCookie.setHttpOnly(true);
                    response.addCookie(clearCookie);
                }
            }
        }

        // Invalidate HTTP session
        try {
            request.getSession().invalidate();
        } catch (IllegalStateException e) {
            logger.warn("Session already invalidated during logout");
        }

        return "redirect:/logout-success";
    }

    @GetMapping("/logout-success")
    public String logoutSuccess(Model model) {
        model.addAttribute("message", "You have been logged out successfully. See you soon!");
        return "logout-success"; // renders logout-success.html
    }
}
