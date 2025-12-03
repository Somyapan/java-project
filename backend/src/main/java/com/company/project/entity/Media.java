package com.company.project.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import com.fasterxml.jackson.annotation.JsonIgnore;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Entity representing user-uploaded media (images and videos).
 * Supports thumbnail generation and persistent storage.
 */
@Entity
@Table(
    name = "media",
    indexes = {
        @Index(name = "idx_media_user", columnList = "user_id"),
        @Index(name = "idx_media_food", columnList = "food_id"),
        @Index(name = "idx_media_created", columnList = "createdAt")
    }
)
public class Media {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "food_id")
    private Food food;

    @NotBlank
    @Column(nullable = false, length = 20)
    private String type; // "image" or "video"

    @NotBlank
    @Column(nullable = false, length = 100)
    private String mime; // MIME type (e.g., image/jpeg, video/mp4)

    @NotBlank
    @Column(nullable = false, length = 500)
    private String path; // File path or object storage URL

    @Column(length = 500)
    private String thumbnailPath; // Path to thumbnail (for images/videos)

    @Column
    private Long sizeBytes; // File size in bytes

    @Column(length = 100)
    private String originalFilename;

    @NotNull
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    // === Constructors ===
    public Media() {}

    public Media(String type, String mime, String path, Long sizeBytes) {
        this.type = type;
        this.mime = mime;
        this.path = path;
        this.sizeBytes = sizeBytes;
        this.createdAt = LocalDateTime.now();
    }

    // === Getters & Setters ===
    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public Food getFood() {
        return food;
    }

    public void setFood(Food food) {
        this.food = food;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getMime() {
        return mime;
    }

    public void setMime(String mime) {
        this.mime = mime;
    }

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }

    public String getThumbnailPath() {
        return thumbnailPath;
    }

    public void setThumbnailPath(String thumbnailPath) {
        this.thumbnailPath = thumbnailPath;
    }

    public Long getSizeBytes() {
        return sizeBytes;
    }

    public void setSizeBytes(Long sizeBytes) {
        this.sizeBytes = sizeBytes;
    }

    public String getOriginalFilename() {
        return originalFilename;
    }

    public void setOriginalFilename(String originalFilename) {
        this.originalFilename = originalFilename;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    // === Business Logic ===
    public boolean isImage() {
        return "image".equalsIgnoreCase(type);
    }

    public boolean isVideo() {
        return "video".equalsIgnoreCase(type);
    }

    public String getFormattedSize() {
        if (sizeBytes == null) return "Unknown";
        
        double kb = sizeBytes / 1024.0;
        if (kb < 1024) return String.format("%.2f KB", kb);
        
        double mb = kb / 1024.0;
        if (mb < 1024) return String.format("%.2f MB", mb);
        
        double gb = mb / 1024.0;
        return String.format("%.2f GB", gb);
    }

    // === Equality & HashCode ===
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Media)) return false;
        Media media = (Media) o;
        return id != null && id.equals(media.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}
