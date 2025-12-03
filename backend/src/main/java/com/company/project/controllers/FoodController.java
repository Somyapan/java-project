package com.company.project.controllers;

import com.company.project.entity.Food;
import com.company.project.entity.User;
import com.company.project.repository.FoodRepository;
import com.company.project.repository.UserRepository;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Controller
public class FoodController {

    private static final Logger logger = LoggerFactory.getLogger(FoodController.class);

    private final FoodRepository foodRepo;
    private final UserRepository userRepo;

    @Autowired
    private SimpMessagingTemplate messagingTemplate;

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
            Food savedFood = foodRepo.save(food);
            logger.info("Food submitted: {} by user: {} with location: {}", 
                savedFood.getName(), user.getUsername(), savedFood.getLocationString());

            // Send real-time WebSocket notification to dashboard
            try {
                Map<String, Object> notification = new HashMap<>();
                notification.put("action", "new_food");
                notification.put("food_id", savedFood.getId());
                notification.put("food_name", savedFood.getName());
                notification.put("city", savedFood.getCity());
                notification.put("country", savedFood.getCountry());
                notification.put("latitude", savedFood.getLatitude());
                notification.put("longitude", savedFood.getLongitude());
                notification.put("username", user.getUsername());
                notification.put("timestamp", LocalDateTime.now().toString());
                
                messagingTemplate.convertAndSend("/topic/foods", notification);
                logger.info("WebSocket notification sent for food: {}", savedFood.getId());
            } catch (Exception e) {
                logger.warn("Failed to send WebSocket notification: {}", e.getMessage());
                // Continue even if WebSocket fails
            }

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

        // Send WebSocket notification for like update
        try {
            Map<String, Object> notification = new HashMap<>();
            notification.put("action", "food_liked");
            notification.put("food_id", food.getId());
            notification.put("likes", food.getLikes());
            notification.put("timestamp", LocalDateTime.now().toString());
            
            messagingTemplate.convertAndSend("/topic/foods", notification);
        } catch (Exception e) {
            logger.warn("Failed to send like WebSocket notification: {}", e.getMessage());
        }

        return "redirect:/food?liked";
    }
}
