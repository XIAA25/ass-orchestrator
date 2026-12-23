package com.ass.repositories;

import com.ass.domain.gacha.Rarity;
import com.ass.entities.RarityEntity;
import com.ass.entitymappers.RarityEntityMapper;
import com.ass.exceptions.RarityNotFoundException;
import com.ass.genericrepositories.RarityCoreRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

@Repository
public class RarityRepositoryImpl implements RarityCoreRepository {

    @Autowired
    private RarityRepository rarityRepository;

    @Autowired
    private RarityEntityMapper rarityEntityMapper;

    @Override
    public List<Rarity> findAll() {
        return rarityRepository.findAllOrderByPosition().stream()
                .map(rarityEntityMapper::toDomain)
                .toList();
    }

    @Override
    public void replaceAll(List<Rarity> rarities) {
        Map<Long, RarityEntity> stored =
                rarityRepository.findAll().stream().collect(Collectors.toMap(RarityEntity::getId, Function.identity()));
        List<RarityEntity> kept = new ArrayList<>();
        for (int position = 0; position < rarities.size(); position++) {
            Rarity rarity = rarities.get(position);
            RarityEntity rarityEntity = rarity.id() == null ? new RarityEntity() : stored.remove(rarity.id());
            if (rarityEntity == null) {
                throw new RarityNotFoundException(rarity.id());
            }
            rarityEntityMapper.copyToEntity(rarity, position, rarityEntity);
            kept.add(rarityEntity);
        }
        rarityRepository.saveAll(kept);
        rarityRepository.deleteAll(stored.values());
    }
}
