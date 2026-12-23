package com.ass.gacha;

import com.ass.domain.gacha.GachaItem;
import com.ass.domain.gacha.GachaItemBuilder;
import com.ass.domain.image.Image;
import com.ass.exceptions.GachaItemNameAlreadyTakenException;
import com.ass.exceptions.GachaItemNotFoundException;
import com.ass.exceptions.InvalidGachaItemException;
import com.ass.exceptions.RarityNotFoundException;
import com.ass.genericrepositories.GachaItemCoreRepository;
import com.ass.genericrepositories.MetaGameCoreRepository;
import com.ass.genericrepositories.OwnedItemCoreRepository;
import com.ass.genericrepositories.RarityCoreRepository;
import com.ass.services.ImageService;
import com.ass.services.ImageShrinker;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The items players collect (gacha spec, G-D1). */
@Service
public class GachaItemService {

    static final int NAME_MAX_LENGTH = 60;
    static final int DESCRIPTION_MAX_LENGTH = 500;
    /** Of the upload: what is stored is much smaller. */
    static final int IMAGE_MAX_BYTES = 10 * 1024 * 1024;

    /** Sharp on every screen: items are shown much smaller than this. */
    static final int IMAGE_MAX_SIDE = 800;

    @Autowired
    private MetaGameCoreRepository metaGameCoreRepository;

    @Autowired
    private RarityCoreRepository rarityCoreRepository;

    @Autowired
    private GachaItemCoreRepository gachaItemCoreRepository;

    @Autowired
    private OwnedItemCoreRepository ownedItemCoreRepository;

    @Autowired
    private ImageService imageService;

    @Autowired
    private ImageShrinker imageShrinker;

    @Transactional(readOnly = true)
    public List<GachaItem> listItems(long rarityId) {
        requireRarity(rarityId);
        return gachaItemCoreRepository.findByRarityId(rarityId);
    }

    @Transactional
    public GachaItem createItem(GachaItem gachaItem, byte[] image) {
        byte[] smallImage = shrink(image);
        metaGameCoreRepository.lockMetaGame();
        GachaItem valid = validate(gachaItem);
        return gachaItemCoreRepository.save(GachaItemBuilder.builder(valid)
                .imageId(imageService.create(smallImage, IMAGE_MAX_BYTES))
                .build());
    }

    @Transactional
    public GachaItem updateItem(GachaItem gachaItem, byte[] image) {
        byte[] smallImage = image == null ? null : shrink(image);
        metaGameCoreRepository.lockMetaGame();
        GachaItem current = requireItem(gachaItem.id());
        GachaItem valid = GachaItemBuilder.builder(validate(gachaItem))
                .authorId(current.authorId())
                .build();
        if (smallImage == null) {
            return gachaItemCoreRepository.save(
                    GachaItemBuilder.builder(valid).imageId(current.imageId()).build());
        }
        GachaItem updated = gachaItemCoreRepository.save(GachaItemBuilder.builder(valid)
                .imageId(imageService.create(smallImage, IMAGE_MAX_BYTES))
                .build());
        imageService.delete(current.imageId());
        return updated;
    }

    @Transactional
    public void deleteItem(long id) {
        metaGameCoreRepository.lockMetaGame();
        GachaItem gachaItem = requireItem(id);
        ownedItemCoreRepository.deleteByItemId(id);
        gachaItemCoreRepository.deleteById(id);
        imageService.delete(gachaItem.imageId());
    }

    @Transactional(readOnly = true)
    public boolean isNameTaken(String name) {
        return gachaItemCoreRepository.findByNameIgnoreCase(name.trim()).isPresent();
    }

    @Transactional(readOnly = true)
    public Image getItemImage(long id) {
        return imageService.getImage(requireItem(id).imageId());
    }

    /** Before the lock: it can take a second, and every cycle that ends waits for that lock. */
    private byte[] shrink(byte[] image) {
        return imageShrinker.shrink(image, IMAGE_MAX_BYTES, IMAGE_MAX_SIDE);
    }

    /** Returns it as it is stored: name and description trimmed. */
    private GachaItem validate(GachaItem gachaItem) {
        String name = gachaItem.name().trim();
        if (name.isEmpty() || name.length() > NAME_MAX_LENGTH) {
            throw new InvalidGachaItemException(
                    String.format("The name must be 1 to %d characters long", NAME_MAX_LENGTH));
        }
        String description = gachaItem.description().trim();
        if (description.isEmpty() || description.length() > DESCRIPTION_MAX_LENGTH) {
            throw new InvalidGachaItemException(
                    String.format("The description must be 1 to %d characters long", DESCRIPTION_MAX_LENGTH));
        }
        requireRarity(gachaItem.rarityId());
        // An item keeps its own name, also in other capitals.
        if (gachaItemCoreRepository
                .findByNameIgnoreCase(name)
                .filter(sameName -> !sameName.id().equals(gachaItem.id()))
                .isPresent()) {
            throw new GachaItemNameAlreadyTakenException(name);
        }
        return GachaItemBuilder.builder(gachaItem)
                .name(name)
                .description(description)
                .build();
    }

    private void requireRarity(long rarityId) {
        if (rarityCoreRepository.findAll().stream()
                .noneMatch(rarity -> rarity.id().equals(rarityId))) {
            throw new RarityNotFoundException(rarityId);
        }
    }

    private GachaItem requireItem(long id) {
        return gachaItemCoreRepository.findById(id).orElseThrow(() -> new GachaItemNotFoundException(id));
    }
}
