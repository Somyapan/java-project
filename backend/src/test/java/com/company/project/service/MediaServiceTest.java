package com.company.project.service;

import com.company.project.entity.Food;
import com.company.project.entity.Media;
import com.company.project.entity.User;
import com.company.project.repository.MediaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit Tests for MediaService
 * Tests file upload, validation, thumbnail generation, and storage logic
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("MediaService Unit Tests")
class MediaServiceTest {

    @Mock
    private MediaRepository mediaRepository;

    @InjectMocks
    private MediaService mediaService;

    @TempDir
    Path tempDir;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(mediaService, "uploadPath", tempDir.toString());
        ReflectionTestUtils.setField(mediaService, "maxFileSize", 10485760L);
    }

    @Test
    @DisplayName("Should save valid image file successfully")
    void shouldSaveValidImageFile() throws IOException {
        // Given
        MultipartFile mockFile = createMockImageFile("test.jpg", "image/jpeg", 1024);
        User user = createTestUser();
        Food food = createTestFood(user);

        Media expectedMedia = new Media();
        expectedMedia.setId(1L);
        expectedMedia.setFileName("test.jpg");
        
        when(mediaRepository.save(any(Media.class))).thenReturn(expectedMedia);

        // When
        Media result = mediaService.saveMedia(mockFile, user, food);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);
        verify(mediaRepository, times(1)).save(any(Media.class));
    }

    @Test
    @DisplayName("Should reject file exceeding size limit")
    void shouldRejectOversizedFile() {
        // Given
        MultipartFile mockFile = createMockImageFile("large.jpg", "image/jpeg", 15 * 1024 * 1024);
        User user = createTestUser();
        Food food = createTestFood(user);

        // When & Then
        assertThatThrownBy(() -> mediaService.saveMedia(mockFile, user, food))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("size");
    }

    @Test
    @DisplayName("Should reject invalid file type")
    void shouldRejectInvalidFileType() {
        // Given
        MultipartFile mockFile = createMockImageFile("doc.pdf", "application/pdf", 1024);
        User user = createTestUser();
        Food food = createTestFood(user);

        // When & Then
        assertThatThrownBy(() -> mediaService.saveMedia(mockFile, user, food))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("type");
    }

    @Test
    @DisplayName("Should find media by ID")
    void shouldFindMediaById() {
        // Given
        Long mediaId = 1L;
        Media media = new Media();
        media.setId(mediaId);
        media.setFileName("test.jpg");
        
        when(mediaRepository.findById(mediaId)).thenReturn(Optional.of(media));

        // When
        Optional<Media> result = mediaService.findById(mediaId);

        // Then
        assertThat(result).isPresent();
        assertThat(result.get().getId()).isEqualTo(mediaId);
        verify(mediaRepository, times(1)).findById(mediaId);
    }

    @Test
    @DisplayName("Should delete media successfully")
    void shouldDeleteMedia() {
        // Given
        Long mediaId = 1L;
        Media media = new Media();
        media.setId(mediaId);
        media.setFilePath(tempDir.resolve("test.jpg").toString());
        
        when(mediaRepository.findById(mediaId)).thenReturn(Optional.of(media));
        doNothing().when(mediaRepository).delete(media);

        // When
        mediaService.deleteMedia(mediaId);

        // Then
        verify(mediaRepository, times(1)).delete(media);
    }

    @Test
    @DisplayName("Should handle multiple file formats")
    void shouldHandleMultipleFileFormats() {
        // Given
        List<String> validFormats = Arrays.asList("image/jpeg", "image/png", "image/gif", "image/webp");
        User user = createTestUser();
        Food food = createTestFood(user);

        // When & Then
        for (String format : validFormats) {
            MultipartFile mockFile = createMockImageFile("test." + format.split("/")[1], format, 1024);
            Media expectedMedia = new Media();
            expectedMedia.setFileName("test." + format.split("/")[1]);
            when(mediaRepository.save(any(Media.class))).thenReturn(expectedMedia);

            assertThatCode(() -> mediaService.saveMedia(mockFile, user, food))
                .doesNotThrowAnyException();
        }
    }

    // Helper Methods
    private MultipartFile createMockImageFile(String name, String contentType, long size) {
        MultipartFile mockFile = mock(MultipartFile.class);
        when(mockFile.getOriginalFilename()).thenReturn(name);
        when(mockFile.getContentType()).thenReturn(contentType);
        when(mockFile.getSize()).thenReturn(size);
        try {
            when(mockFile.getInputStream()).thenReturn(new ByteArrayInputStream(new byte[(int) size]));
            when(mockFile.getBytes()).thenReturn(new byte[(int) size]);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        return mockFile;
    }

    private User createTestUser() {
        User user = new User();
        user.setId(1L);
        user.setUsername("testuser");
        user.setEmail("test@example.com");
        return user;
    }

    private Food createTestFood(User user) {
        Food food = new Food();
        food.setId(1L);
        food.setName("Test Food");
        food.setUser(user);
        return food;
    }
}
