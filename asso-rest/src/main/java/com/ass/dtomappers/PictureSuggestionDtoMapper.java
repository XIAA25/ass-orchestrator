package com.ass.dtomappers;

import com.ass.domain.gacha.PictureSuggestion;
import com.ass.dto.PictureSuggestionDto;
import com.ass.dto.PictureSuggestionDtoBuilder;
import org.springframework.stereotype.Component;

@Component
public class PictureSuggestionDtoMapper {

    public PictureSuggestionDto toDto(PictureSuggestion pictureSuggestion) {
        return PictureSuggestionDtoBuilder.builder()
                .imageUrl(String.format("/api/gacha/picture-suggestions/%s/image", pictureSuggestion.id()))
                .build();
    }
}
