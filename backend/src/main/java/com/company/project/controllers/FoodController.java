package com.company.project.controllers;

import com.company.project.entity.Food;
import com.company.project.entity.User;
import com.company.project.repository.FoodRepository;
import com.company.project.repository.UserRepository;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

@Controller
public class FoodController {

    private final FoodRepository foodRepo;
    private final UserRepository userRepo;

    @Autowired
    public FoodController(FoodRepository foodRepo, UserRepository userRepo) {
        this.foodRepo = foodRepo;
        this.userRepo = userRepo;
    }

    // === Show food submission form + list of foods ===
    @GetMapping("/food")
    public String showFoodForm(Model model) {
        model.addAttribute("foods", foodRepo.findAllByOrderBySubmittedAtDesc());
        model.addAttribute("food", new Food()); // for form binding
        return "food"; // renders food.html
    }

    // === Handle food submission ===
    @PostMapping("/food")
    public String submitFood(@Valid @ModelAttribute("food") Food food,
                             BindingResult result,
                             @AuthenticationPrincipal UserDetails userDetails) {
        if (result.hasErrors()) {
            return "food"; // redisplay form with validation errors
        }
        User user = userRepo.findByUsernameIgnoreCase(userDetails.getUsername())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        food.setSubmittedBy(user);
        foodRepo.save(food);
        return "redirect:/food?submitted";
    }

    // === Like a food submission ===
    @PostMapping("/food/{id}/like")
    public String likeFood(@PathVariable Long id) {
        Food food = foodRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Food not found"));
        food.addLike();
        foodRepo.save(food);
        return "redirect:/food?liked";
    }
}
