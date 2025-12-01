package com.company.project.controllers;

import com.company.project.entity.User;
import com.company.project.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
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

    // === LOGIN ===
    @GetMapping("/login")
    public String loginPage(Model model, HttpServletRequest request) {
        CsrfToken token = (CsrfToken) request.getAttribute("_csrf");
        model.addAttribute("_csrf", token);
        return "login";
    }

    // === REGISTER ===
    @GetMapping("/register")
    public String registerPage(Model model) {
        model.addAttribute("user", new User());
        return "register";
    }

    @PostMapping("/register")
    public String handleRegister(@Valid @ModelAttribute("user") User user,
                                 BindingResult result,
                                 Model model) {
        if (result.hasErrors()) {
            return "register";
        }

        if (userRepo.findByUsernameIgnoreCase(user.getUsername()).isPresent()) {
            model.addAttribute("error", "Username already exists");
            return "register";
        }

        user.setPassword(encoder.encode(user.getPassword()));

        if (user.getRole() == null || user.getRole().isBlank()) {
            user.setRole("USER");
        }

        user.setEnabled(true);
        userRepo.save(user);

        return "redirect:/login?registered";
    }

    // === SETTINGS ===
    @GetMapping("/settings")
    public String settingsPage(Model model, @AuthenticationPrincipal UserDetails principal) {
        if (principal != null) {
            User u = userRepo.findByUsernameIgnoreCase(principal.getUsername()).orElse(null);
            model.addAttribute("user", u);
        }
        return "settings";
    }

    @PostMapping("/settings")
    public String updateSettings(@AuthenticationPrincipal UserDetails principal,
                                 @RequestParam(required = false) String gender,
                                 @RequestParam(required = false) Integer age,
                                 @RequestParam(required = false) String city,
                                 @RequestParam(required = false) String state,
                                 @RequestParam(required = false) String country,
                                 @RequestParam(required = false) String password) {
        if (principal != null) {
            User u = userRepo.findByUsernameIgnoreCase(principal.getUsername()).orElseThrow();

            if (gender != null) u.setGender(gender);
            if (age != null) u.setAge(age);
            if (city != null) u.setCity(city);
            if (state != null) u.setState(state);
            if (country != null) u.setCountry(country);

            if (password != null && !password.isBlank()) {
                u.setPassword(encoder.encode(password));
            }

            userRepo.save(u);
        }
        return "redirect:/settings?updated";
    }
}
