package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;
import java.util.List;

/** One activity on the board: {@code playing.size()} of {@code capacity} seats are in use. */
@RecordBuilder
public record BoardActivityDto(
        long id,
        String name,
        int capacity,
        List<QueuePlayerDto> playing,
        List<QueuePlayerDto> offered,
        List<QueuePlayerDto> waiting) {}
