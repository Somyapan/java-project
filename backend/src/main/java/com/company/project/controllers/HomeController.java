package com.company.project.controllers;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    // Redirect root to landing page (dynamic Thymeleaf template)
    @GetMapping("/")
    public String redirectToLanding(Model model) {
        model.addAttribute("welcome", "Welcome to FoodVerse!");
        return "index"; // renders index.html from templates/
    }

    // Serve a dedicated home page (optional)
    @GetMapping("/home")
    public String homePage(Model model) {
        model.addAttribute("message", "Explore FoodVerse — share and discover foods worldwide!");
        return "home"; // renders home.html from templates/
    }
}
