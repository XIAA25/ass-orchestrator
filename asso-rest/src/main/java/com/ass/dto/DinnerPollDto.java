package com.ass.dto;

import com.ass.domain.dinner.DinnerPhase;
import io.soabase.recordbuilder.core.RecordBuilder;
import java.time.Instant;
import java.util.List;

@RecordBuilder
public record DinnerPollDto(
        long id,
        DinnerPhase phase,
        Instant votingEndsAt,
        Instant orderingEndsAt,
        boolean hidden,
        List<DinnerOptionDto> options,
        List<DinnerParticipantDto> participants) {}
