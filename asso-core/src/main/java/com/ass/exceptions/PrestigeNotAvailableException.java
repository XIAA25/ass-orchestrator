package com.ass.exceptions;

public class PrestigeNotAvailableException extends RuntimeException {
    public PrestigeNotAvailableException(int unlocksThisRun, int threshold) {
        super(String.format(
                "You can prestige after unlocking %d repeatable achievements. You have %d in this run",
                threshold, unlocksThisRun));
    }
}
