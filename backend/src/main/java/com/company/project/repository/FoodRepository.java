package com.company.project.repository;

import com.company.project.entity.Food;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface FoodRepository extends JpaRepository<Food, Long> {

    // Find foods by city (for location analytics)
    List<Food> findByCityIgnoreCase(String city);

    // Find foods submitted by a specific user (nested property resolution)
    List<Food> findBySubmittedBy_UsernameIgnoreCase(String username);

    // Count foods by name (for popularity chart)
    long countByNameIgnoreCase(String name);

    // Count foods by country (for global analytics)
    long countByCountryIgnoreCase(String country);

    // Count foods submitted by a specific user
    long countBySubmittedBy_Id(Long userId);

    // Find top 5 foods by likes (for trending section)
    List<Food> findTop5ByOrderByLikesDesc();

    // Find all foods ordered by submission time (latest first)
    List<Food> findAllByOrderBySubmittedAtDesc();

    // Eager fetch submittedBy to avoid LazyInitializationException in templates
    @org.springframework.data.jpa.repository.Query("SELECT f FROM Food f JOIN FETCH f.submittedBy ORDER BY f.submittedAt DESC")
    List<Food> findAllWithUserOrderBySubmittedAtDesc();

    // Paginated version for scalability
    Page<Food> findAllByOrderBySubmittedAtDesc(Pageable pageable);

    // --- Custom JPQL: Food popularity grouped by name ---
    @Query("SELECT f.name AS name, COUNT(f) AS count FROM Food f GROUP BY f.name ORDER BY count DESC")
    List<FoodPopularity> getFoodPopularity();

    // Projection interface for food popularity
    interface FoodPopularity {
        String getName();
        long getCount();
    }
}
