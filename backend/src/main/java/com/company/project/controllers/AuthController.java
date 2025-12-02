package com.company.project.controllers;

import com.company.project.entity.User;
import com.company.project.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

@Controller
public class AuthController {

    private final UserRepository userRepo;
    private final PasswordEncoder encoder;

    @Autowired
    public AuthController(UserRepository userRepo, PasswordEncoder encoder) {
        this.userRepo = userRepo;
        this.encoder = encoder;
    }

    // === LOGIN PAGE ===
    @GetMapping("/login")
    public String loginPage(Model model, HttpServletRequest request) {
        CsrfToken token = (CsrfToken) request.getAttribute("_csrf");
        model.addAttribute("_csrf", token);
        return "login"; // renders login.html
    }

    // === REGISTER PAGE ===
    @GetMapping("/register")
    public String registerPage(Model model) {
        model.addAttribute("user", new User());
        return "register"; // renders register.html
    }

    // === REGISTER SUBMISSION ===
    @PostMapping("/register")
    public String handleRegister(@Valid @ModelAttribute("user") User user,
                                 BindingResult result,
                                 Model model) {
        if (result.hasErrors()) {
            return "register";
        }

        // Check if username already exists
        if (userRepo.findByUsernameIgnoreCase(user.getUsername()).isPresent()) {
            model.addAttribute("error", "Username already exists. Please choose a different one.");
            return "register";
        }

        // Encode password with BCrypt
        user.setPassword(encoder.encode(user.getPassword()));

        // Set default role if not provided
        if (user.getRole() == null || user.getRole().isBlank()) {
            user.setRole("USER");
        }

        // Enable user by default
        user.setEnabled(true);

        // Save to database
        userRepo.save(user);

        // Redirect to login with success message
        return "redirect:/login?registered";
    }
}
