package com.ass.domain.queue;

import io.soabase.recordbuilder.core.RecordBuilder;
import java.util.List;

/** One activity on the board: its settings players may see, and its queue. */
@RecordBuilder
public record BoardActivity(
        long id,
        String name,
        int capacity,
        List<QueuePlayer> playing,
        List<QueuePlayer> offered,
        List<QueuePlayer> waiting) {}
