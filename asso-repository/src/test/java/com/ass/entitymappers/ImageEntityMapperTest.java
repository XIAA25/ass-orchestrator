package com.ass.entitymappers;

import static org.assertj.core.api.Assertions.assertThat;

import com.ass.domain.image.Image;
import com.ass.domain.image.ImageBuilder;
import com.ass.entities.ImageEntity;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ImageEntityMapperTest {

    private static final byte[] DATA = {1, 2, 3};

    @InjectMocks
    private ImageEntityMapper imageEntityMapper;

    @Test
    void toDomainCopiesEveryField() {
        ImageEntity imageEntity = ImageEntity.builder()
                .contentType("image/png")
                .sizeBytes(3)
                .sha256("abc")
                .data(DATA)
                .build();
        imageEntity.setId(4L);

        assertThat(imageEntityMapper.toDomain(imageEntity))
                .usingRecursiveComparison()
                .isEqualTo(ImageBuilder.builder()
                        .id(4L)
                        .contentType("image/png")
                        .data(DATA)
                        .sha256("abc")
                        .build());
    }

    @Test
    void toEntityDerivesTheSizeFromTheBytesAndLeavesTheIdUnset() {
        Image image = ImageBuilder.builder()
                .id(99L)
                .contentType("image/webp")
                .data(DATA)
                .sha256("abc")
                .build();

        ImageEntity imageEntity = imageEntityMapper.toEntity(image);

        assertThat(imageEntity.getId()).isNull();
        assertThat(imageEntity.getSizeBytes()).isEqualTo(3);
        assertThat(imageEntity.getContentType()).isEqualTo("image/webp");
        assertThat(imageEntity.getSha256()).isEqualTo("abc");
        assertThat(imageEntity.getData()).isEqualTo(DATA);
    }
}
