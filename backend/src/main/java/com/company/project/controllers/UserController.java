package com.company.project.controllers;

import com.company.project.entity.User;
import com.company.project.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
public class UserController {

    private final UserRepository repo;
    private final BCryptPasswordEncoder encoder;

    @Autowired
    public UserController(UserRepository repo, BCryptPasswordEncoder encoder) {
        this.repo = repo;
        this.encoder = encoder;
    }

    // Show list of users
    @GetMapping("/user")
    public String showUserPage(Model model) {
        model.addAttribute("users", repo.findAll());
        return "user"; // renders user.html
    }

    // Add a user manually (admin use only)
    @PostMapping("/user")
    public String addUser(@RequestParam String username,
                          @RequestParam String password,
                          @RequestParam(defaultValue = "USER") String role) {
        User user = new User();
        user.setUsername(username);
        user.setPassword(encoder.encode(password)); // ✅ encode password
        user.setRole(role);
        user.setEnabled(true);
        repo.save(user);
        return "redirect:/user?added";
    }

    // Delete user
    @PostMapping("/user/delete/{id}")
    public String deleteUser(@PathVariable Long id) {
        repo.deleteById(id);
        return "redirect:/user?deleted";
    }
}
