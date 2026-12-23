package com.ass.repositories;

import com.ass.domain.gacha.GachaItem;
import com.ass.entities.GachaItemEntity;
import com.ass.entitymappers.GachaItemEntityMapper;
import com.ass.exceptions.GachaItemNameAlreadyTakenException;
import com.ass.exceptions.GachaItemNotFoundException;
import com.ass.genericrepositories.GachaItemCoreRepository;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;

@Repository
public class GachaItemRepositoryImpl implements GachaItemCoreRepository {

    static final String NAME_UNIQUE_INDEX = "ux_gacha_item_name_lower";

    @Autowired
    private GachaItemRepository gachaItemRepository;

    @Autowired
    private GachaItemEntityMapper gachaItemEntityMapper;

    @Override
    public List<GachaItem> findAll() {
        return gachaItemRepository.findAll().stream()
                .map(gachaItemEntityMapper::toDomain)
                .toList();
    }

    @Override
    public List<GachaItem> findByRarityId(long rarityId) {
        return gachaItemRepository.findByRarityIdOrderByName(rarityId).stream()
                .map(gachaItemEntityMapper::toDomain)
                .toList();
    }

    @Override
    public Map<Long, Integer> countByRarityId() {
        return gachaItemRepository.countByRarity().stream()
                .collect(Collectors.toMap(
                        GachaItemRepository.RarityCount::getRarityId, GachaItemRepository.RarityCount::getItems));
    }

    @Override
    public Optional<GachaItem> findById(long id) {
        return gachaItemRepository.findById(id).map(gachaItemEntityMapper::toDomain);
    }

    @Override
    public Optional<GachaItem> findByNameIgnoreCase(String name) {
        return gachaItemRepository.findByNameIgnoreCase(name).map(gachaItemEntityMapper::toDomain);
    }

    @Override
    public GachaItem save(GachaItem gachaItem) {
        GachaItemEntity gachaItemEntity = gachaItem.id() == null
                ? new GachaItemEntity()
                : gachaItemRepository
                        .findById(gachaItem.id())
                        .orElseThrow(() -> new GachaItemNotFoundException(gachaItem.id()));
        gachaItemEntityMapper.copyToEntity(gachaItem, gachaItemEntity);
        try {
            // Flush now so a unique-index violation surfaces here, where it can be translated.
            return gachaItemEntityMapper.toDomain(gachaItemRepository.saveAndFlush(gachaItemEntity));
        } catch (DataIntegrityViolationException e) {
            if (e.getCause() instanceof ConstraintViolationException constraintViolation
                    && NAME_UNIQUE_INDEX.equalsIgnoreCase(constraintViolation.getConstraintName())) {
                throw new GachaItemNameAlreadyTakenException(gachaItem.name());
            }
            throw e;
        }
    }

    @Override
    public void deleteById(long id) {
        gachaItemRepository.deleteById(id);
        // Now, so its image can be deleted after it.
        gachaItemRepository.flush();
    }
}
