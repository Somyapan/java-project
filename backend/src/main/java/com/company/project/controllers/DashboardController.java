package com.company.project.controllers;

import com.company.project.entity.Food;
import com.company.project.repository.FoodRepository;
import com.company.project.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
public class DashboardController {

    private final FoodRepository foodRepo;
    private final UserRepository userRepo;
    private final ObjectMapper objectMapper;

    @Autowired
    public DashboardController(FoodRepository foodRepo, UserRepository userRepo, ObjectMapper objectMapper) {
        this.foodRepo = foodRepo;
        this.userRepo = userRepo;
        this.objectMapper = objectMapper;
    }

    @GetMapping("/dashboard")
    public String showDashboard(Model model) {
        // --- Recent submissions (latest first) - use eager fetch to avoid lazy init ---
        List<Food> foods = foodRepo.findAllWithUserOrderBySubmittedAtDesc();
        model.addAttribute("foods", foods);

        // --- Food popularity (group by name, count submissions) ---
        Map<String, Long> foodCounts = new HashMap<>();
        List<FoodRepository.FoodPopularity> popularity = foodRepo.getFoodPopularity();
        for (FoodRepository.FoodPopularity row : popularity) {
            foodCounts.put(row.getName(), row.getCount());
        }
        model.addAttribute("foodCounts", foodCounts);
        // provide JSON-safe strings for client-side charts (avoid relying on #json expression object)
        try {
            model.addAttribute("foodCountsJson", objectMapper.writeValueAsString(foodCounts));
        } catch (Exception ex) {
            model.addAttribute("foodCountsJson", "{}");
        }

        // --- Gender distribution ---
        Map<String, Long> genderCounts = new HashMap<>();
        genderCounts.put("Male", userRepo.countByGender("Male"));
        genderCounts.put("Female", userRepo.countByGender("Female"));
        genderCounts.put("Other", userRepo.countByGender("Other"));
        model.addAttribute("genderCounts", genderCounts);
        try {
            model.addAttribute("genderCountsJson", objectMapper.writeValueAsString(genderCounts));
        } catch (Exception ex) {
            model.addAttribute("genderCountsJson", "{}");
        }

        // --- Age distribution ---
        Map<String, Long> ageBuckets = new HashMap<>();
        ageBuckets.put("Under 18", userRepo.countByAgeBetween(1, 17));
        ageBuckets.put("18-30", userRepo.countByAgeBetween(18, 30));
        ageBuckets.put("31-50", userRepo.countByAgeBetween(31, 50));
        ageBuckets.put("50+", userRepo.countByAgeBetween(51, 120));
        model.addAttribute("ageBuckets", ageBuckets);
        try {
            model.addAttribute("ageBucketsJson", objectMapper.writeValueAsString(ageBuckets));
        } catch (Exception ex) {
            model.addAttribute("ageBucketsJson", "{}");
        }

        // --- Top liked foods ---
        List<Food> topFoods = foodRepo.findTop5ByOrderByLikesDesc();
        model.addAttribute("topFoods", topFoods);

        return "dashboard"; // renders dashboard.html
    }
}
