package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;

/** @param taken whether an item has this name; nothing else is told about that item */
@RecordBuilder
public record ItemNameCheckDto(boolean taken) {}
