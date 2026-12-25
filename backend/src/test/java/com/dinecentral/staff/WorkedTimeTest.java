package com.dinecentral.staff;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class WorkedTimeTest {

    private static final Instant NINE = Instant.parse("2026-01-05T09:00:00Z");

    @Test
    void aFinishedSessionIsClockOutMinusClockIn() {
        assertThat(WorkedTime.minutes(NINE, Instant.parse("2026-01-05T17:30:00Z"), Instant.parse("2026-01-09T00:00:00Z"))).isEqualTo(510);
    }

    @Test
    void anOpenSessionCountsUpToNow() {
        assertThat(WorkedTime.minutes(NINE, null, Instant.parse("2026-01-05T10:15:30Z"))).isEqualTo(75); // partial minutes are dropped
    }

    @Test
    void neverNegativeEvenIfTheClockMovesBackwards() {
        assertThat(WorkedTime.minutes(NINE, null, NINE.minusSeconds(600))).isZero();
    }

    @Test
    void formatsAsHoursAndMinutes() {
        assertThat(WorkedTime.label(425)).isEqualTo("7h 05m");
        assertThat(WorkedTime.label(0)).isEqualTo("0h 00m");
    }
}
