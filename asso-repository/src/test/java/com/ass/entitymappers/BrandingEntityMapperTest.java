package com.ass.entitymappers;

import static org.assertj.core.api.Assertions.assertThat;

import com.ass.domain.settings.Branding;
import com.ass.domain.settings.BrandingBuilder;
import com.ass.entities.BrandingEntity;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class BrandingEntityMapperTest {

    private static final Branding BRANDING = BrandingBuilder.builder()
            .name("XIAA-play")
            .primaryColor("#f97316")
            .secondaryColor("#5b4bff")
            .currencyName("burgers")
            .playerAddress("http://192.168.1.20")
            .logoImageId(3L)
            .build();

    @InjectMocks
    private BrandingEntityMapper brandingEntityMapper;

    @Test
    void toDomainCopiesEveryField() {
        BrandingEntity brandingEntity = BrandingEntity.builder()
                .name("XIAA-play")
                .primaryColor("#f97316")
                .secondaryColor("#5b4bff")
                .currencyName("burgers")
                .playerAddress("http://192.168.1.20")
                .logoImageId(3L)
                .build();

        assertThat(brandingEntityMapper.toDomain(brandingEntity)).isEqualTo(BRANDING);
    }

    @Test
    void copyToEntityKeepsTheLoadedIdAndCreationTime() {
        Instant created = Instant.parse("2026-12-21T19:00:00Z");
        BrandingEntity loaded =
                BrandingEntity.builder().name("old").primaryColor("#000000").build();
        loaded.setId(1L);
        loaded.setCreated(created);

        brandingEntityMapper.copyToEntity(BRANDING, loaded);

        assertThat(loaded.getId()).isEqualTo(1L);
        assertThat(loaded.getCreated()).isEqualTo(created);
        assertThat(brandingEntityMapper.toDomain(loaded)).isEqualTo(BRANDING);
    }
}
