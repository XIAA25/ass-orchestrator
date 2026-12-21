package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;

/** What players see of an activity that is on. The current number of players arrives with joining. */
@RecordBuilder
public record ActivityDto(Long id, String name, int capacity) {}
