package com.ass.domain.queue;

import io.soabase.recordbuilder.core.RecordBuilder;
import java.util.List;

/**
 * One activity on the board: its settings players may see, and its queue.
 *
 * @param coinsPerCycle what a counted cycle pays; 0 when it pays nothing
 */
@RecordBuilder
public record BoardActivity(
        long id,
        String name,
        int capacity,
        int coinsPerCycle,
        List<QueuePlayer> playing,
        List<QueuePlayer> offered,
        List<QueuePlayer> waiting) {}
