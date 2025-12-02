package com.company.project.controllers;

import com.company.project.repository.FoodRepository;
import com.company.project.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.*;

@Controller
public class PublicController {

    @Autowired
    private FoodRepository foodRepo;

    @Autowired
    private UserRepository userRepo;

    @Autowired
    private ObjectMapper objectMapper;

    /**
     * Public landing page - visible to all users (authenticated or not)
     * Shows food analytics, popular foods, and community statistics
     */
    @GetMapping("/landing")
    public String landing(Model model) {
        try {
            // Get all foods with eager loading
            var foods = foodRepo.findAllWithUserOrderBySubmittedAtDesc();
            
            // Top 5 most liked foods
            var topFoods = foodRepo.findTop5ByOrderByLikesDesc();
            
            // Count statistics
            long foodCount = foodRepo.count();
            long userCount = userRepo.count();
            long totalLikes = foods.stream().mapToLong(f -> f.getLikes()).sum();
            
            // Gender distribution - count each gender manually
            Map<String, Long> genderMap = new LinkedHashMap<>();
            genderMap.put("Male", userRepo.countByGender("Male"));
            genderMap.put("Female", userRepo.countByGender("Female"));
            genderMap.put("Other", userRepo.countByGender("Other"));
            
            // Country distribution (top 10)
            var countryDist = userRepo.getCountryDistribution();
            Map<String, Long> countryMap = new LinkedHashMap<>();
            countryDist.stream().limit(10).forEach(row -> {
                String country = (String) row[0];
                Long count = ((Number) row[1]).longValue();
                countryMap.put(country != null ? country : "Unknown", count);
            });
            
            // Food popularity (top 10)
            var foodPopularity = foodRepo.getFoodPopularity();
            Map<String, Long> foodMap = new LinkedHashMap<>();
            foodPopularity.stream().limit(10).forEach(item -> 
                foodMap.put(item.getName(), item.getCount())
            );
            
            // Age distribution
            Map<String, Long> ageMap = new LinkedHashMap<>();
            ageMap.put("13-20", userRepo.countByAgeBetween(13, 20));
            ageMap.put("21-30", userRepo.countByAgeBetween(21, 30));
            ageMap.put("31-40", userRepo.countByAgeBetween(31, 40));
            ageMap.put("41-50", userRepo.countByAgeBetween(41, 50));
            ageMap.put("51+", userRepo.countByAgeBetween(51, 150));
            
            // Add to model
            model.addAttribute("foodCount", foodCount);
            model.addAttribute("userCount", userCount);
            model.addAttribute("totalLikes", totalLikes);
            model.addAttribute("topFoods", topFoods);
            model.addAttribute("recentFoods", foods.stream().limit(6).toList());
            
            // JSON for charts
            model.addAttribute("genderCountsJson", objectMapper.writeValueAsString(genderMap));
            model.addAttribute("countryMapJson", objectMapper.writeValueAsString(countryMap));
            model.addAttribute("foodMapJson", objectMapper.writeValueAsString(foodMap));
            model.addAttribute("ageBucketsJson", objectMapper.writeValueAsString(ageMap));
            
            return "landing";
        } catch (Exception e) {
            e.printStackTrace();
            model.addAttribute("error", "Failed to load analytics");
            return "landing";
        }
    }
}
