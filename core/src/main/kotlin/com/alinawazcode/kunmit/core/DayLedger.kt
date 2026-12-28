package com.alinawazcode.kunmit.core

import java.time.Clock
import java.time.LocalDate

data class DayLedger(
    val day: LocalDate,
    val earnedSeconds: Int = 0,
    val usedSeconds: Int = 0,
    val emergencyUsed: Boolean = false,
    val emergencyRemainingSeconds: Int = 0,
    val pendingMillis: Int = 0,
) {
    val remainingSeconds: Int
        get() = (earnedSeconds - usedSeconds).coerceAtLeast(0) + emergencyRemainingSeconds
}

object LedgerRules {
    const val SECONDS_PER_COMMIT = 600
    const val DAILY_CAP_SECONDS = 5_400
    const val EMERGENCY_SECONDS = 300

    fun forToday(existing: DayLedger?, clock: Clock): DayLedger {
        val today = LocalDate.now(clock)
        return existing?.takeIf { it.day == today } ?: DayLedger(today)
    }

    fun awardCommit(day: DayLedger): DayLedger = day.copy(
        earnedSeconds = (day.earnedSeconds + SECONDS_PER_COMMIT).coerceAtMost(DAILY_CAP_SECONDS)
    )

    fun activateEmergency(day: DayLedger): DayLedger =
        if (day.emergencyUsed) day else day.copy(
            emergencyUsed = true,
            emergencyRemainingSeconds = EMERGENCY_SECONDS,
        )

    fun spendMillis(day: DayLedger, elapsedMillis: Long): DayLedger {
        if (elapsedMillis <= 0) return day
        val available = day.remainingSeconds
        if (available == 0) return day.copy(pendingMillis = 0)

        val elapsed = day.pendingMillis.toLong() + elapsedMillis
        val seconds = minOf(available.toLong(), elapsed / 1_000L).toInt()
        val earnedRemaining = (day.earnedSeconds - day.usedSeconds).coerceAtLeast(0)
        val earnedSpent = minOf(seconds, earnedRemaining)
        val emergencySpent = seconds - earnedSpent
        val remainingAfter = available - seconds

        return day.copy(
            usedSeconds = day.usedSeconds + earnedSpent,
            emergencyRemainingSeconds = day.emergencyRemainingSeconds - emergencySpent,
            pendingMillis = if (remainingAfter > 0) (elapsed % 1_000L).toInt() else 0,
        )
    }
}

/** Limits a delayed poll to two seconds, so screen-off or process suspension cannot drain hours. */
object UsageMeter {
    fun billableMillis(
        previousElapsedRealtime: Long?,
        nowElapsedRealtime: Long,
        previousAppWasSelected: Boolean,
        screenWasInteractive: Boolean,
    ): Long {
        if (previousElapsedRealtime == null || !previousAppWasSelected || !screenWasInteractive) {
            return 0
        }
        return (nowElapsedRealtime - previousElapsedRealtime).coerceIn(0, 2_000)
    }
}
