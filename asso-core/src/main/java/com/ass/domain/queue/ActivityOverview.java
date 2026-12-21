package com.ass.domain.queue;

import io.soabase.recordbuilder.core.RecordBuilder;

/** An activity with the number of players currently playing on it (the m of "m/n"). */
@RecordBuilder
public record ActivityOverview(Activity activity, int playingCount) {}
