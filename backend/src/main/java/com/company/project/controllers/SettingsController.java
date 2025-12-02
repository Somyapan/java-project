package com.company.project.controllers;

import com.company.project.entity.User;
import com.company.project.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class SettingsController {

    private final UserRepository userRepo;
    private final PasswordEncoder encoder;

    @Autowired
    public SettingsController(UserRepository userRepo, PasswordEncoder encoder) {
        this.userRepo = userRepo;
        this.encoder = encoder;
    }

    // === GET /settings - Show settings form ===
    @GetMapping("/settings")
    public String showSettingsPage(@AuthenticationPrincipal UserDetails principal, Model model) {
        if (principal == null) {
            return "redirect:/login";
        }

        User user = userRepo.findByUsernameIgnoreCase(principal.getUsername())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        model.addAttribute("user", user);
        return "settings"; // renders settings.html
    }

    // === POST /settings - Update user profile ===
    @PostMapping("/settings")
    public String updateSettings(@AuthenticationPrincipal UserDetails principal,
                                 @RequestParam(required = false) String gender,
                                 @RequestParam(required = false) Integer age,
                                 @RequestParam(required = false) String city,
                                 @RequestParam(required = false) String state,
                                 @RequestParam(required = false) String country,
                                 @RequestParam(required = false) String password) {

        if (principal == null) {
            return "redirect:/login";
        }

        User user = userRepo.findByUsernameIgnoreCase(principal.getUsername())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        // Update optional fields only if provided
        if (gender != null && !gender.isBlank()) {
            user.setGender(gender);
        }
        if (age != null && age > 0) {
            user.setAge(age);
        }
        if (city != null && !city.isBlank()) {
            user.setCity(city);
        }
        if (state != null && !state.isBlank()) {
            user.setState(state);
        }
        if (country != null && !country.isBlank()) {
            user.setCountry(country);
        }

        // Update password only if provided and not blank
        if (password != null && !password.isBlank()) {
            user.setPassword(encoder.encode(password));
        }

        userRepo.save(user);
        return "redirect:/settings?updated";
    }
}