package com.ass.domain.events;

import io.soabase.recordbuilder.core.RecordBuilder;
import java.util.List;

/** These players' plays ended and counted as cycles, however they ended. */
@RecordBuilder
public record CyclesCompleted(List<Long> userIds) {}
