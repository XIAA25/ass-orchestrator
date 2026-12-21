package com.ass.entitymappers;

import com.ass.domain.image.Image;
import com.ass.domain.image.ImageBuilder;
import com.ass.entities.ImageEntity;
import org.springframework.stereotype.Component;

@Component
public class ImageEntityMapper {

    public Image toDomain(ImageEntity imageEntity) {
        return ImageBuilder.builder()
                .id(imageEntity.getId())
                .contentType(imageEntity.getContentType())
                .data(imageEntity.getData())
                .sha256(imageEntity.getSha256())
                .build();
    }

    /** For a new image (null id). The size is derived from the bytes. */
    public ImageEntity toEntity(Image image) {
        return ImageEntity.builder()
                .contentType(image.contentType())
                .sizeBytes(image.data().length)
                .sha256(image.sha256())
                .data(image.data())
                .build();
    }
}
