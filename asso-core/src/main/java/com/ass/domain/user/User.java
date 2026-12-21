package com.ass.domain.user;

import io.soabase.recordbuilder.core.RecordBuilder;

@RecordBuilder
public record User(Long id, String username, Role role, boolean gachaOptIn, boolean achievementsOptIn) {}
