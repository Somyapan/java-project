package com.company.project.repository;

import com.company.project.entity.Media;
import com.company.project.entity.User;
import com.company.project.entity.Food;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Repository for Media entity operations.
 * Handles media file metadata storage and retrieval.
 */
@Repository
public interface MediaRepository extends JpaRepository<Media, Long> {

    /**
     * Find all media uploaded by a specific user.
     */
    List<Media> findByUserOrderByCreatedAtDesc(User user);

    /**
     * Find all media associated with a specific food item.
     */
    List<Media> findByFoodOrderByCreatedAtAsc(Food food);

    /**
     * Find media by type (image or video).
     */
    List<Media> findByTypeOrderByCreatedAtDesc(String type);

    /**
     * Find recent media uploads within a time range.
     */
    @Query("SELECT m FROM Media m WHERE m.createdAt >= :since ORDER BY m.createdAt DESC")
    List<Media> findRecentMedia(@Param("since") LocalDateTime since);

    /**
     * Count total media uploads by a user.
     */
    long countByUser(User user);

    /**
     * Count media by type.
     */
    long countByType(String type);

    /**
     * Calculate total storage used by a user.
     */
    @Query("SELECT COALESCE(SUM(m.sizeBytes), 0) FROM Media m WHERE m.user = :user")
    Long calculateTotalSizeByUser(@Param("user") User user);

    /**
     * Find orphaned media (not associated with any food).
     */
    @Query("SELECT m FROM Media m WHERE m.food IS NULL")
    List<Media> findOrphanedMedia();

    /**
     * Find large files exceeding a certain size.
     */
    @Query("SELECT m FROM Media m WHERE m.sizeBytes > :maxSize ORDER BY m.sizeBytes DESC")
    List<Media> findLargeFiles(@Param("maxSize") Long maxSize);
}
