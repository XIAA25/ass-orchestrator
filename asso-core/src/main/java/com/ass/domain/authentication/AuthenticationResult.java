package com.ass.domain.authentication;

import com.ass.domain.user.User;
import io.soabase.recordbuilder.core.RecordBuilder;

@RecordBuilder
public record AuthenticationResult(User user, IssuedTokens tokens) {}
