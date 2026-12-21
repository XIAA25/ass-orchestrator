package com.ass.repositories;

import com.ass.domain.settings.Branding;
import com.ass.entities.BrandingEntity;
import com.ass.entitymappers.BrandingEntityMapper;
import com.ass.genericrepositories.BrandingCoreRepository;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

@Repository
public class BrandingRepositoryImpl implements BrandingCoreRepository {

    @Autowired
    private BrandingRepository brandingRepository;

    @Autowired
    private BrandingEntityMapper brandingEntityMapper;

    @Override
    public Branding find() {
        return brandingEntityMapper.toDomain(theRow(brandingRepository.findAllInOrder()));
    }

    @Override
    public Branding findForUpdate() {
        return brandingEntityMapper.toDomain(theRow(brandingRepository.findAllInOrderForUpdate()));
    }

    @Override
    public Branding save(Branding branding) {
        BrandingEntity brandingEntity = theRow(brandingRepository.findAllInOrder());
        brandingEntityMapper.copyToEntity(branding, brandingEntity);
        return brandingEntityMapper.toDomain(brandingRepository.save(brandingEntity));
    }

    private static BrandingEntity theRow(List<BrandingEntity> rows) {
        if (rows.isEmpty()) {
            throw new IllegalStateException("The branding row is missing: migration V7 creates it");
        }
        return rows.getFirst();
    }
}
