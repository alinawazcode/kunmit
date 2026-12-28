package com.alinawazcode.kunmit.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UsageEventWindowTest {
    @Test fun normalPollingKeepsSmallOverlap() {
        val window = UsageEventWindows.next(100_000, 10_000, 101_000, 11_000)
        assertFalse(window.clockChanged)
        assertEquals(99_500, window.fromMillis)
        assertEquals(101_001, window.toMillis)
    }

    @Test fun movingDateForwardRequeriesOnlyRecentEvents() {
        val nextDay = 100_000L + 86_400_000L
        val window = UsageEventWindows.next(100_000, 10_000, nextDay, 11_000)
        assertTrue(window.clockChanged)
        assertEquals(nextDay - 60_000, window.fromMillis)
        assertEquals(nextDay + 1, window.toMillis)
    }

    @Test fun movingDateBackwardNeverQueriesTheFuture() {
        val window = UsageEventWindows.next(86_500_000, 10_000, 100_000, 11_000)
        assertTrue(window.clockChanged)
        assertEquals(40_000, window.fromMillis)
        assertEquals(100_001, window.toMillis)
    }

    @Test fun ordinaryLongDelayKeepsWindowBounded() {
        val window = UsageEventWindows.next(100_000, 10_000, 200_000, 110_000)
        assertFalse(window.clockChanged)
        assertEquals(140_000, window.fromMillis)
    }
}
