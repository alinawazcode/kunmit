package com.alinawazcode.kunmit.core

/** Usage events use wall time, which can jump when the phone's date or time changes. */
data class UsageEventWindow(val fromMillis: Long, val toMillis: Long, val clockChanged: Boolean)

object UsageEventWindows {
    private const val LOOKBACK_MILLIS = 60_000L
    private const val OVERLAP_MILLIS = 500L
    private const val CLOCK_JUMP_MILLIS = 5_000L

    fun next(
        previousWallMillis: Long?,
        previousElapsedMillis: Long?,
        nowWallMillis: Long,
        nowElapsedMillis: Long,
    ): UsageEventWindow {
        val clockChanged = previousWallMillis != null && previousElapsedMillis != null &&
            kotlin.math.abs(
                (nowWallMillis - previousWallMillis) - (nowElapsedMillis - previousElapsedMillis)
            ) > CLOCK_JUMP_MILLIS
        val oldest = nowWallMillis - LOOKBACK_MILLIS
        val from = if (clockChanged || previousWallMillis == null) oldest else
            maxOf(oldest, previousWallMillis - OVERLAP_MILLIS).coerceAtMost(nowWallMillis)
        return UsageEventWindow(from, nowWallMillis + 1, clockChanged)
    }
}
