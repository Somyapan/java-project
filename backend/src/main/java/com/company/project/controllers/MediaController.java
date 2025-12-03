package com.company.project.controllers;

import com.company.project.entity.Media;
import com.company.project.entity.User;
import com.company.project.repository.MediaRepository;
import com.company.project.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.List;

/**
 * Controller for handling media file uploads (images and videos).
 * Implements secure file upload with validation, thumbnail generation, and persistent storage.
 */
@Controller
@RequestMapping("/api/media")
public class MediaController {

    private static final Logger logger = LoggerFactory.getLogger(MediaController.class);

    // Allowed MIME types
    private static final Set<String> ALLOWED_IMAGE_TYPES = Set.of(
        "image/jpeg", "image/jpg", "image/png", "image/gif", "image/webp"
    );
    
    private static final Set<String> ALLOWED_VIDEO_TYPES = Set.of(
        "video/mp4", "video/mpeg", "video/quicktime", "video/webm"
    );

    private static final long MAX_IMAGE_SIZE = 10 * 1024 * 1024; // 10MB
    private static final long MAX_VIDEO_SIZE = 50 * 1024 * 1024; // 50MB

    @Value("${upload.path:/app/uploads}")
    private String uploadPath;

    @Autowired
    private MediaRepository mediaRepo;

    @Autowired
    private UserRepository userRepo;

    /**
     * Upload a media file (image or video).
     * Generates thumbnails for images and validates file types/sizes.
     */
    @PostMapping("/upload")
    @ResponseBody
    public ResponseEntity<?> uploadMedia(
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal UserDetails principal) {

        try {
            // Validate user
            if (principal == null) {
                return ResponseEntity.status(401).body(Map.of("error", "User not authenticated"));
            }

            User user = userRepo.findByUsername(principal.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found"));

            // Validate file
            if (file.isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of("error", "File is empty"));
            }

            String contentType = file.getContentType();
            if (contentType == null) {
                return ResponseEntity.badRequest().body(Map.of("error", "Unable to determine file type"));
            }

            // Check if file type is allowed
            boolean isImage = ALLOWED_IMAGE_TYPES.contains(contentType);
            boolean isVideo = ALLOWED_VIDEO_TYPES.contains(contentType);

            if (!isImage && !isVideo) {
                return ResponseEntity.badRequest().body(Map.of("error", 
                    "Invalid file type. Only images (JPEG, PNG, GIF, WebP) and videos (MP4, MPEG, MOV, WebM) are allowed"));
            }

            // Check file size
            long fileSize = file.getSize();
            if (isImage && fileSize > MAX_IMAGE_SIZE) {
                return ResponseEntity.badRequest().body(Map.of("error", 
                    "Image file too large. Maximum size is 10MB"));
            }
            if (isVideo && fileSize > MAX_VIDEO_SIZE) {
                return ResponseEntity.badRequest().body(Map.of("error", 
                    "Video file too large. Maximum size is 50MB"));
            }

            // Generate unique filename
            String originalFilename = file.getOriginalFilename();
            String extension = "";
            if (originalFilename != null && originalFilename.contains(".")) {
                extension = originalFilename.substring(originalFilename.lastIndexOf("."));
            }
            String filename = UUID.randomUUID().toString() + extension;

            // Create upload directory if it doesn't exist
            Path uploadDir = Paths.get(uploadPath);
            if (!Files.exists(uploadDir)) {
                Files.createDirectories(uploadDir);
            }

            // Save file
            Path filePath = uploadDir.resolve(filename);
            file.transferTo(filePath.toFile());
            logger.info("File uploaded: {} (size: {} bytes)", filename, fileSize);

            // Generate thumbnail for images
            String thumbnailFilename = null;
            if (isImage) {
                try {
                    thumbnailFilename = generateThumbnail(filePath.toString(), uploadDir.toString());
                    logger.info("Thumbnail generated: {}", thumbnailFilename);
                } catch (Exception e) {
                    logger.warn("Failed to generate thumbnail: {}", e.getMessage());
                    // Continue without thumbnail
                }
            }

            // Save metadata to database
            Media media = new Media();
            media.setUser(user);
            media.setType(isImage ? "image" : "video");
            media.setMime(contentType);
            media.setPath("/uploads/" + filename);
            media.setThumbnailPath(thumbnailFilename != null ? "/uploads/" + thumbnailFilename : null);
            media.setSizeBytes(fileSize);
            media.setOriginalFilename(originalFilename);
            
            media = mediaRepo.save(media);

            // Return response
            Map<String, Object> response = new HashMap<>();
            response.put("id", media.getId());
            response.put("path", media.getPath());
            response.put("thumbnail_path", media.getThumbnailPath());
            response.put("mime", media.getMime());
            response.put("size", media.getFormattedSize());
            response.put("type", media.getType());

            return ResponseEntity.ok(response);

        } catch (IOException e) {
            logger.error("File upload failed: {}", e.getMessage(), e);
            return ResponseEntity.status(500).body(Map.of("error", 
                "Failed to upload file: " + e.getMessage()));
        } catch (Exception e) {
            logger.error("Unexpected error during upload: {}", e.getMessage(), e);
            return ResponseEntity.status(500).body(Map.of("error", 
                "Unexpected error: " + e.getMessage()));
        }
    }

    /**
     * Generate thumbnail for an image file.
     * Creates a 200px wide thumbnail maintaining aspect ratio.
     */
    private String generateThumbnail(String imagePath, String uploadDir) throws IOException {
        BufferedImage original = ImageIO.read(new File(imagePath));
        if (original == null) {
            throw new IOException("Unable to read image file");
        }

        // Calculate thumbnail dimensions (max width 200px, maintain aspect ratio)
        int targetWidth = 200;
        int targetHeight = (int) (original.getHeight() * ((double) targetWidth / original.getWidth()));

        // Create thumbnail
        BufferedImage thumbnail = new BufferedImage(targetWidth, targetHeight, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2d = thumbnail.createGraphics();
        
        // Enable high-quality rendering
        g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        
        g2d.drawImage(original.getScaledInstance(targetWidth, targetHeight, Image.SCALE_SMOOTH), 0, 0, null);
        g2d.dispose();

        // Save thumbnail
        String thumbFilename = "thumb_" + UUID.randomUUID() + ".jpg";
        File thumbFile = new File(uploadDir, thumbFilename);
        ImageIO.write(thumbnail, "jpg", thumbFile);

        return thumbFilename;
    }

    /**
     * Get user's uploaded media.
     */
    @GetMapping("/my-media")
    @ResponseBody
    public ResponseEntity<?> getMyMedia(@AuthenticationPrincipal UserDetails principal) {
        if (principal == null) {
            return ResponseEntity.status(401).body(Map.of("error", "User not authenticated"));
        }

        User user = userRepo.findByUsername(principal.getUsername())
            .orElseThrow(() -> new RuntimeException("User not found"));

        List<Media> mediaList = mediaRepo.findByUserOrderByCreatedAtDesc(user);
        
        return ResponseEntity.ok(Map.of(
            "media", mediaList,
            "total_count", mediaList.size(),
            "total_size", mediaRepo.calculateTotalSizeByUser(user)
        ));
    }

    /**
     * Delete a media file.
     */
    @DeleteMapping("/{id}")
    @ResponseBody
    public ResponseEntity<?> deleteMedia(@PathVariable Long id,
                                         @AuthenticationPrincipal UserDetails principal) {
        if (principal == null) {
            return ResponseEntity.status(401).body(Map.of("error", "User not authenticated"));
        }

        Optional<Media> mediaOpt = mediaRepo.findById(id);
        if (mediaOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        Media media = mediaOpt.get();
        
        // Verify ownership
        if (!media.getUser().getUsername().equals(principal.getUsername())) {
            return ResponseEntity.status(403).body(Map.of("error", "Not authorized to delete this file"));
        }

        // Delete physical files
        try {
            deleteFileIfExists(media.getPath());
            if (media.getThumbnailPath() != null) {
                deleteFileIfExists(media.getThumbnailPath());
            }
        } catch (IOException e) {
            logger.warn("Failed to delete physical files: {}", e.getMessage());
        }

        // Delete from database
        mediaRepo.delete(media);
        logger.info("Media deleted: {}", id);

        return ResponseEntity.ok(Map.of("message", "Media deleted successfully"));
    }

    private void deleteFileIfExists(String relativePath) throws IOException {
        String filename = relativePath.substring(relativePath.lastIndexOf("/") + 1);
        Path filePath = Paths.get(uploadPath, filename);
        Files.deleteIfExists(filePath);
    }
}
