package com.ass.exceptions;

public class AchievementRuleNotFoundException extends NotFoundException {
    public AchievementRuleNotFoundException(long id) {
        super(String.format("Achievement with id %d not found", id));
    }
}
