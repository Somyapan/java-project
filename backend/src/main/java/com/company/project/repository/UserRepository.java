package com.company.project.repository;

import com.company.project.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    // Case-sensitive lookup
    Optional<User> findByUsername(String username);

    // Case-insensitive lookup (recommended for login/registration)
    Optional<User> findByUsernameIgnoreCase(String username);

    // Aggregation queries
    long countByGender(String gender);
    long countByAgeBetween(int minAge, int maxAge);
    long countByRole(String role);

    // Case-insensitive filters
    List<User> findByCityIgnoreCase(String city);
    List<User> findByCountryIgnoreCase(String country);

    // Role-based queries
    List<User> findByRole(String role);
    List<User> findByRoleIgnoreCase(String role);

    // Active users
    List<User> findByEnabledTrue();

    // --- Custom JPQL: City distribution ---
    @Query("SELECT u.city AS city, COUNT(u) AS count FROM User u GROUP BY u.city ORDER BY count DESC")
    List<Object[]> getCityDistribution();

    // --- Custom JPQL: Country distribution ---
    @Query("SELECT u.country AS country, COUNT(u) AS count FROM User u GROUP BY u.country ORDER BY count DESC")
    List<Object[]> getCountryDistribution();
}
