package com.dinecentral.staff;

import java.time.Duration;
import java.time.Instant;

/** Pure time arithmetic, kept separate so it is easy to test. */
public final class WorkedTime {

    private WorkedTime() {
    }

    /** Whole minutes between in and out (or `now` if still open). Never negative. */
    public static long minutes(Instant in, Instant out, Instant now) {
        Instant end = out != null ? out : now;
        return Math.max(0, Duration.between(in, end).toMinutes());
    }

    /** "7h 05m" style label. */
    public static String label(long minutes) {
        return (minutes / 60) + "h " + String.format("%02d", minutes % 60) + "m";
    }
}
