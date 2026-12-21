package com.ass.genericrepositories;

import com.ass.domain.image.Image;
import java.util.Optional;

public interface ImageCoreRepository {

    /** Stores a new image (its id is ignored) and returns its id. */
    long create(Image image);

    Optional<Image> findById(long id);

    void deleteById(long id);
}
