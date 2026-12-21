package com.ass.repositories;

import com.ass.domain.image.Image;
import com.ass.entitymappers.ImageEntityMapper;
import com.ass.genericrepositories.ImageCoreRepository;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

@Repository
public class ImageRepositoryImpl implements ImageCoreRepository {

    @Autowired
    private ImageRepository imageRepository;

    @Autowired
    private ImageEntityMapper imageEntityMapper;

    @Override
    public long create(Image image) {
        return imageRepository.save(imageEntityMapper.toEntity(image)).getId();
    }

    @Override
    public Optional<Image> findById(long id) {
        return imageRepository.findById(id).map(imageEntityMapper::toDomain);
    }

    @Override
    public void deleteById(long id) {
        imageRepository.deleteById(id);
    }
}
