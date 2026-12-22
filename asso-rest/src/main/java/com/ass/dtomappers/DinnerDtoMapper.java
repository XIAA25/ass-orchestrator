package com.ass.dtomappers;

import com.ass.domain.dinner.DinnerParticipant;
import com.ass.domain.dinner.DinnerPoll;
import com.ass.domain.dinner.DinnerResult;
import com.ass.domain.dinner.DinnerView;
import com.ass.dto.DinnerDto;
import com.ass.dto.DinnerDtoBuilder;
import com.ass.dto.DinnerOptionDto;
import com.ass.dto.DinnerOptionDtoBuilder;
import com.ass.dto.DinnerParticipantDto;
import com.ass.dto.DinnerParticipantDtoBuilder;
import com.ass.dto.DinnerPollDto;
import com.ass.dto.DinnerPollDtoBuilder;
import org.springframework.stereotype.Component;

// Response-only DTO: maps outbound only.
@Component
public class DinnerDtoMapper {

    public DinnerDto toDto(DinnerView dinnerView) {
        return DinnerDtoBuilder.builder()
                .now(dinnerView.now())
                .poll(dinnerView.poll() == null ? null : toPollDto(dinnerView))
                .build();
    }

    private static DinnerPollDto toPollDto(DinnerView dinnerView) {
        DinnerPoll dinnerPoll = dinnerView.poll();
        return DinnerPollDtoBuilder.builder()
                .id(dinnerPoll.id())
                .phase(dinnerPoll.phase())
                .votingEndsAt(dinnerPoll.votingEndsAt())
                .orderingEndsAt(dinnerPoll.orderingEndsAt())
                .hidden(dinnerPoll.hidden())
                .options(dinnerView.results().stream()
                        .map(DinnerDtoMapper::toOptionDto)
                        .toList())
                .participants(dinnerView.participants().stream()
                        .map(DinnerDtoMapper::toParticipantDto)
                        .toList())
                .build();
    }

    private static DinnerOptionDto toOptionDto(DinnerResult dinnerResult) {
        return DinnerOptionDtoBuilder.builder()
                .restaurantId(dinnerResult.restaurant().id())
                .name(dinnerResult.restaurant().name())
                .mapsUrl(dinnerResult.restaurant().mapsUrl())
                .shortlisted(dinnerResult.shortlisted())
                .points(dinnerResult.points())
                .build();
    }

    private static DinnerParticipantDto toParticipantDto(DinnerParticipant dinnerParticipant) {
        return DinnerParticipantDtoBuilder.builder()
                .userId(dinnerParticipant.response().userId())
                .username(dinnerParticipant.username())
                .choiceIds(dinnerParticipant.response().choiceIds())
                .optedOut(dinnerParticipant.response().optedOut())
                .orderRestaurantId(dinnerParticipant.response().orderRestaurantId())
                .orderText(dinnerParticipant.response().orderText())
                .build();
    }
}
