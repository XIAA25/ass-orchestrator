package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;

/**
 * What players see of an activity that is on.
 *
 * @param playing players currently playing (the m of "m/n"); players holding a turn offer are not counted
 * @param capacity players at the same time (the n of "m/n")
 */
@RecordBuilder
public record ActivityDto(Long id, String name, int playing, int capacity) {}
