package com.ass.dtomappers;

import static org.assertj.core.api.Assertions.assertThat;

import com.ass.domain.gacha.PictureSuggestionBuilder;
import com.ass.dto.PictureSuggestionDtoBuilder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PictureSuggestionDtoMapperTest {

    @InjectMocks
    private PictureSuggestionDtoMapper pictureSuggestionDtoMapper;

    @Test
    void theDtoSaysWhereToGetThePicture() {
        assertThat(pictureSuggestionDtoMapper.toDto(
                        PictureSuggestionBuilder.builder().id("abc").build()))
                .usingRecursiveComparison()
                .isEqualTo(PictureSuggestionDtoBuilder.builder()
                        .imageUrl("/api/gacha/picture-suggestions/abc/image")
                        .build());
    }
}
