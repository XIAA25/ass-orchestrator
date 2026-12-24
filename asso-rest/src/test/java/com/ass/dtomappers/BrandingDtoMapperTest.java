package com.ass.dtomappers;

import static org.assertj.core.api.Assertions.assertThat;

import com.ass.domain.settings.BrandingBuilder;
import com.ass.dto.BrandingDtoBuilder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class BrandingDtoMapperTest {

    @InjectMocks
    private BrandingDtoMapper brandingDtoMapper;

    @Test
    void toDtoExposesTheLogoAsTheUrlThatServesIt() {
        assertThat(brandingDtoMapper.toDto(BrandingBuilder.builder()
                        .name("XIAA-play")
                        .primaryColor("#f97316")
                        .secondaryColor("#5b4bff")
                        .currencyName("burgers")
                        .playerAddress("http://192.168.1.20")
                        .logoImageId(12L)
                        .build()))
                .isEqualTo(BrandingDtoBuilder.builder()
                        .name("XIAA-play")
                        .primaryColor("#f97316")
                        .secondaryColor("#5b4bff")
                        .currencyName("burgers")
                        .playerAddress("http://192.168.1.20")
                        .logoUrl("/api/images/12")
                        .build());
    }

    @Test
    void withoutALogoTheUrlIsNull() {
        assertThat(brandingDtoMapper
                        .toDto(BrandingBuilder.builder()
                                .name("XIAA-play")
                                .primaryColor("#f97316")
                                .build())
                        .logoUrl())
                .isNull();
    }
}
