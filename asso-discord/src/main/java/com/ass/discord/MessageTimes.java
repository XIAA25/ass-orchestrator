package com.ass.discord;

/** A length of time as the messages write it. No clock times: the server does not know the reader's time zone. */
final class MessageTimes {

    private MessageTimes() {}

    /** Whole minutes read as minutes, anything else as seconds: "2 minutes", "90 seconds". */
    static String inWords(long seconds) {
        if (seconds % 60 != 0) {
            return seconds + " seconds";
        }
        long minutes = seconds / 60;
        return minutes == 1 ? "1 minute" : minutes + " minutes";
    }

    /** For longer times, where seconds do not matter: rounded up to whole minutes. */
    static String inWholeMinutes(long seconds) {
        return inWords((seconds + 59) / 60 * 60);
    }
}
