package com.company.project.controllers;

import com.company.project.entity.Food;
import com.company.project.entity.User;
import com.company.project.repository.FoodRepository;
import com.company.project.repository.UserRepository;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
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

    // === GET /food - Show form and list ===
    @GetMapping("/food")
    public String showFoodForm(Model model) {
        // Eagerly load submittedBy to prevent LazyInitializationException
        model.addAttribute("foods", foodRepo.findAllWithUserOrderBySubmittedAtDesc());
        model.addAttribute("food", new Food()); // Empty object for form binding
        return "food"; // renders food.html
    }

    // === POST /food - Submit food ===
    @PostMapping("/food")
    public String submitFood(@Valid @ModelAttribute("food") Food food,
                             BindingResult result,
                             @AuthenticationPrincipal UserDetails userDetails,
                             Model model) {

        // Validation errors
        if (result.hasErrors()) {
            model.addAttribute("foods", foodRepo.findAllWithUserOrderBySubmittedAtDesc());
            model.addAttribute("error", "Please fill in all required fields correctly.");
            return "food";
        }

        // Get logged-in user
        if (userDetails == null) {
            return "redirect:/login";
        }

        User user = userRepo.findByUsernameIgnoreCase(userDetails.getUsername())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        // Set submitter
        food.setSubmittedBy(user);

        try {
            // Save food
            foodRepo.save(food);
            return "redirect:/food?submitted";
        } catch (DataIntegrityViolationException e) {
            // Handle duplicate name by same user
            model.addAttribute("foods", foodRepo.findAllWithUserOrderBySubmittedAtDesc());
            model.addAttribute("error", "You already submitted a food item with this name. Please use a different name.");
            return "food";
        }
    }

    // === POST /food/{id}/like - Like a food ===
    @PostMapping("/food/{id}/like")
    public String likeFood(@PathVariable Long id) {
        Food food = foodRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Food not found"));

        food.addLike();
        foodRepo.save(food);

        return "redirect:/food?liked";
    }
}
