package com.ass.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ass.domain.image.Image;
import com.ass.exceptions.ImageNotFoundException;
import com.ass.exceptions.ImageTooLargeException;
import com.ass.exceptions.InvalidImageException;
import com.ass.genericrepositories.ImageCoreRepository;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ImageServiceTest {

    static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 0, 0, 0, 13};
    static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 16};
    static final byte[] WEBP = "RIFF\u0024\0\0\0WEBPVP8 ".getBytes(StandardCharsets.ISO_8859_1);

    @Mock
    private ImageCoreRepository imageCoreRepository;

    @InjectMocks
    private ImageService imageService;

    @Test
    void theTypeIsDetectedFromTheBytes() {
        assertThat(ImageService.detectContentType(PNG)).isEqualTo("image/png");
        assertThat(ImageService.detectContentType(JPEG)).isEqualTo("image/jpeg");
        assertThat(ImageService.detectContentType(WEBP)).isEqualTo("image/webp");
    }

    @Test
    void svgTextAndOtherFilesAreRefused() {
        for (String content : new String[] {"<svg xmlns=\"http://www.w3.org/2000/svg\"/>", "hello", "RIFF0000WAVE"}) {
            assertThatThrownBy(() -> ImageService.detectContentType(content.getBytes(StandardCharsets.UTF_8)))
                    .isInstanceOf(InvalidImageException.class)
                    .hasMessage("Only PNG, JPEG and WebP images are accepted");
        }
    }

    @Test
    void createStoresTheDetectedTypeAndTheHashOfTheBytes() {
        when(imageCoreRepository.create(any(Image.class))).thenReturn(7L);

        assertThat(imageService.create(PNG, 1024)).isEqualTo(7L);

        ArgumentCaptor<Image> stored = ArgumentCaptor.forClass(Image.class);
        verify(imageCoreRepository).create(stored.capture());
        assertThat(stored.getValue().contentType()).isEqualTo("image/png");
        assertThat(stored.getValue().data()).isEqualTo(PNG);
        assertThat(stored.getValue().sha256()).hasSize(64).matches("[0-9a-f]+");
    }

    @Test
    void anEmptyOrTooLargeFileIsRefusedWithoutStoringAnything() {
        assertThatThrownBy(() -> imageService.create(new byte[0], 1024))
                .isInstanceOf(InvalidImageException.class)
                .hasMessage("The file is empty");
        assertThatThrownBy(() -> imageService.create(new byte[2 * 1024 * 1024 + 1], 2 * 1024 * 1024))
                .isInstanceOf(ImageTooLargeException.class)
                .hasMessage("The image must be at most 2 MB");
        verify(imageCoreRepository, never()).create(any());
    }

    @Test
    void anUnknownImageIsNotFound() {
        when(imageCoreRepository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> imageService.getImage(9L))
                .isInstanceOf(ImageNotFoundException.class)
                .hasMessage("Image with id 9 not found");
    }
}
