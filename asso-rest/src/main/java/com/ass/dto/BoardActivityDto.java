package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;
import java.util.List;

/**
 * One activity on the board: {@code playing.size()} of {@code capacity} seats are in use.
 *
 * @param coinsPerCycle what a counted cycle pays players with the meta-game on; 0 when it pays nothing
 */
@RecordBuilder
public record BoardActivityDto(
        long id,
        String name,
        int capacity,
        int coinsPerCycle,
        List<QueuePlayerDto> playing,
        List<QueuePlayerDto> offered,
        List<QueuePlayerDto> waiting) {}
