package com.company.project.controllers;

import com.company.project.entity.Food;
import com.company.project.repository.FoodRepository;
import com.company.project.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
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

    @Autowired
    public DashboardController(FoodRepository foodRepo, UserRepository userRepo) {
        this.foodRepo = foodRepo;
        this.userRepo = userRepo;
    }

    @GetMapping("/dashboard")
    public String showDashboard(Model model) {
        // --- Recent submissions (latest first) ---
        List<Food> foods = foodRepo.findAllByOrderBySubmittedAtDesc();
        model.addAttribute("foods", foods);

        // --- Food popularity (group by name, count submissions) ---
        Map<String, Long> foodCounts = new HashMap<>();
        List<FoodRepository.FoodPopularity> popularity = foodRepo.getFoodPopularity();
        for (FoodRepository.FoodPopularity row : popularity) {
            foodCounts.put(row.getName(), row.getCount());
        }
        model.addAttribute("foodCounts", foodCounts);

        // --- Gender distribution ---
        Map<String, Long> genderCounts = new HashMap<>();
        genderCounts.put("Male", userRepo.countByGender("Male"));
        genderCounts.put("Female", userRepo.countByGender("Female"));
        genderCounts.put("Other", userRepo.countByGender("Other"));
        model.addAttribute("genderCounts", genderCounts);

        // --- Age distribution ---
        Map<String, Long> ageBuckets = new HashMap<>();
        ageBuckets.put("Under 18", userRepo.countByAgeBetween(1, 17));
        ageBuckets.put("18-30", userRepo.countByAgeBetween(18, 30));
        ageBuckets.put("31-50", userRepo.countByAgeBetween(31, 50));
        ageBuckets.put("50+", userRepo.countByAgeBetween(51, 120));
        model.addAttribute("ageBuckets", ageBuckets);

        // --- Top liked foods ---
        List<Food> topFoods = foodRepo.findTop5ByOrderByLikesDesc();
        model.addAttribute("topFoods", topFoods);

        return "dashboard"; // renders dashboard.html
    }
}
