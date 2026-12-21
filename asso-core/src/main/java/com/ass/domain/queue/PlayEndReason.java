package com.ass.domain.queue;

public enum PlayEndReason {
    /** The player pressed done. */
    DONE,
    /** The admin switched the activity off while the player was playing. */
    ACTIVITY_SWITCHED_OFF,
    /** The player accepted a turn offer on another activity (or an admin set them playing there). */
    SWITCHED_ACTIVITY,
    /** An admin kicked the player. */
    KICKED,
    /** The admin ended the session: everyone is kicked out. */
    SESSION_ENDED
}
