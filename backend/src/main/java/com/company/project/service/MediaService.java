package com.company.project.service;

import com.company.project.entity.Food;
import com.company.project.entity.Media;
import com.company.project.entity.User;
import com.company.project.repository.MediaRepository;
import org.imgscalr.Scalr;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/**
 * Media Service - Java 23 Enhanced
 * Handles file uploads, thumbnail generation, and storage
 */
@Service
public class MediaService {

    @Autowired
    private MediaRepository mediaRepository;

    @Value("${upload.path:/app/uploads}")
    private String uploadPath;

    @Value("${upload.max-size-bytes:10485760}") // 10MB default
    private long maxFileSize;

    private static final List<String> ALLOWED_IMAGE_TYPES = Arrays.asList(
        "image/jpeg", "image/jpg", "image/png", "image/gif", "image/webp"
    );

    private static final List<String> ALLOWED_VIDEO_TYPES = Arrays.asList(
        "video/mp4", "video/mpeg", "video/quicktime", "video/webm"
    );

    /**
     * Upload and store media file
     * Java 23: Uses pattern matching and enhanced switch
     */
    public Media uploadMedia(MultipartFile file, User user, Food food) throws IOException {
        // Validate file
        validateFile(file);

        // Determine media type using Java 23 pattern matching
        String mediaType = switch (file.getContentType()) {
            case String ct when ALLOWED_IMAGE_TYPES.contains(ct) -> "image";
            case String ct when ALLOWED_VIDEO_TYPES.contains(ct) -> "video";
            default -> throw new IllegalArgumentException("Unsupported file type: " + file.getContentType());
        };

        // Generate unique filename
        String originalFilename = file.getOriginalFilename();
        String extension = originalFilename != null && originalFilename.contains(".")
                ? originalFilename.substring(originalFilename.lastIndexOf("."))
                : "";
        String uniqueFilename = generateUniqueFilename() + extension;

        // Create upload directory if it doesn't exist
        Path uploadDir = Paths.get(uploadPath);
        if (!Files.exists(uploadDir)) {
            Files.createDirectories(uploadDir);
        }

        // Save original file
        Path filePath = uploadDir.resolve(uniqueFilename);
        Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);

        // Generate thumbnail for images
        String thumbnailPath = null;
        if ("image".equals(mediaType)) {
            thumbnailPath = generateThumbnail(filePath, uniqueFilename);
        }

        // Create Media entity
        Media media = new Media();
        media.setUser(user);
        media.setFood(food);
        media.setType(mediaType);
        media.setMime(file.getContentType());
        media.setPath("/uploads/" + uniqueFilename);
        media.setThumbnailPath(thumbnailPath != null ? "/uploads/thumbnails/" + thumbnailPath : null);
        media.setSizeBytes(file.getSize());

        return mediaRepository.save(media);
    }

    /**
     * Generate thumbnail for images
     */
    private String generateThumbnail(Path originalPath, String originalFilename) {
        try {
            BufferedImage originalImage = ImageIO.read(originalPath.toFile());
            if (originalImage == null) {
                return null;
            }

            // Create thumbnail (300x300 max, maintain aspect ratio)
            BufferedImage thumbnail = Scalr.resize(originalImage, 
                Scalr.Method.QUALITY, 
                Scalr.Mode.FIT_TO_WIDTH,
                300, 300,
                Scalr.OP_ANTIALIAS);

            // Save thumbnail
            Path thumbnailDir = Paths.get(uploadPath, "thumbnails");
            if (!Files.exists(thumbnailDir)) {
                Files.createDirectories(thumbnailDir);
            }

            String thumbnailFilename = "thumb_" + originalFilename;
            File thumbnailFile = thumbnailDir.resolve(thumbnailFilename).toFile();
            
            String format = originalFilename.substring(originalFilename.lastIndexOf(".") + 1);
            ImageIO.write(thumbnail, format, thumbnailFile);

            return thumbnailFilename;

        } catch (IOException e) {
            System.err.println("Failed to generate thumbnail: " + e.getMessage());
            return null;
        }
    }

    /**
     * Validate uploaded file
     */
    private void validateFile(MultipartFile file) {
        if (file.isEmpty()) {
            throw new IllegalArgumentException("File is empty");
        }

        if (file.getSize() > maxFileSize) {
            throw new IllegalArgumentException(
                "File size exceeds maximum allowed size of " + (maxFileSize / 1024 / 1024) + "MB"
            );
        }

        String contentType = file.getContentType();
        if (contentType == null || 
            (!ALLOWED_IMAGE_TYPES.contains(contentType) && !ALLOWED_VIDEO_TYPES.contains(contentType))) {
            throw new IllegalArgumentException("File type not allowed: " + contentType);
        }
    }

    /**
     * Generate unique filename using timestamp and UUID
     */
    private String generateUniqueFilename() {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        String uuid = UUID.randomUUID().toString().substring(0, 8);
        return timestamp + "_" + uuid;
    }

    /**
     * Get media by ID
     */
    public Media getMediaById(Long id) {
        return mediaRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Media not found with id: " + id));
    }

    /**
     * Delete media file and database record
     */
    public void deleteMedia(Long id) throws IOException {
        Media media = getMediaById(id);

        // Delete physical files
        Path filePath = Paths.get(uploadPath).resolve(media.getPath().replace("/uploads/", ""));
        Files.deleteIfExists(filePath);

        if (media.getThumbnailPath() != null) {
            Path thumbnailPath = Paths.get(uploadPath)
                .resolve(media.getThumbnailPath().replace("/uploads/thumbnails/", "thumbnails/"));
            Files.deleteIfExists(thumbnailPath);
        }

        // Delete database record
        mediaRepository.delete(media);
    }

    /**
     * Get all media for a user
     */
    public List<Media> getMediaByUser(User user) {
        return mediaRepository.findByUserOrderByCreatedAtDesc(user);
    }

    /**
     * Get all media for a food item
     */
    public List<Media> getMediaByFood(Food food) {
        return mediaRepository.findByFoodOrderByCreatedAtAsc(food);
    }
}
