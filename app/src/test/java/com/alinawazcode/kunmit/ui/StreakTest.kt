package com.alinawazcode.kunmit.ui

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class StreakTest {
    @Test fun includesTodayAndPreviousDays() {
        assertEquals(3, streakThroughToday(listOf("2027-01-03", "2027-01-02", "2027-01-01"),
            LocalDate.of(2027, 1, 3)))
    }

    @Test fun preservesYesterdayStreakBeforeFirstCommitToday() {
        assertEquals(2, streakThroughToday(listOf("2027-01-02", "2027-01-01"),
            LocalDate.of(2027, 1, 3)))
    }

    @Test fun returnsZeroAfterBreak() {
        assertEquals(0, streakThroughToday(listOf("2027-01-01"), LocalDate.of(2027, 1, 3)))
    }
}
