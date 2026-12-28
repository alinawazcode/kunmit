package com.alinawazcode.kunmit.core

import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DayLedgerTest {
    private val zone = ZoneId.of("Asia/Karachi")
    private val morning = Clock.fixed(Instant.parse("2026-12-28T05:00:00Z"), zone)

    @Test fun nineCommitsReachCapAndTenthAddsNothing() {
        var ledger = LedgerRules.forToday(null, morning)
        repeat(10) { ledger = LedgerRules.awardCommit(ledger) }
        assertEquals(5_400, ledger.earnedSeconds)
        assertEquals(5_400, ledger.remainingSeconds)
    }

    @Test fun spendingUsesOnlyWholeSecondsAndPreservesFractions() {
        val earned = LedgerRules.awardCommit(LedgerRules.forToday(null, morning))
        val first = LedgerRules.spendMillis(earned, 1_250)
        val second = LedgerRules.spendMillis(first, 750)
        assertEquals(599, first.remainingSeconds)
        assertEquals(250, first.pendingMillis)
        assertEquals(598, second.remainingSeconds)
        assertEquals(0, second.pendingMillis)
    }

    @Test fun localMidnightExpiresUnusedBalance() {
        val before = LedgerRules.awardCommit(LedgerRules.forToday(null, morning))
        val nextDay = Clock.fixed(Instant.parse("2026-12-28T19:00:01Z"), zone)
        val after = LedgerRules.forToday(before, nextDay)
        assertEquals(LocalDate.of(2026, 12, 29), after.day)
        assertEquals(0, after.remainingSeconds)
    }

    @Test fun emergencyUnlockWorksOnceAndIsOutsideEarnedCap() {
        val capped = generateSequence(LedgerRules.forToday(null, morning), LedgerRules::awardCommit)
            .drop(9).first()
        val unlocked = LedgerRules.activateEmergency(capped)
        val spent = LedgerRules.spendMillis(unlocked, 5_700_000)
        assertTrue(spent.emergencyUsed)
        assertEquals(0, spent.remainingSeconds)
        assertEquals(5_400, spent.earnedSeconds)
        assertEquals(spent, LedgerRules.activateEmergency(spent))
    }

    @Test fun samplingDoesNotChargeAfterScreenOffOrLongDelay() {
        assertEquals(0L, UsageMeter.billableMillis(100L, 31_000L, true, false))
        assertEquals(2_000L, UsageMeter.billableMillis(100L, 31_000L, true, true))
        assertEquals(0L, UsageMeter.billableMillis(100L, 200L, false, true))
        assertEquals(0L, UsageMeter.billableMillis(null, 200L, true, true))
    }
}
