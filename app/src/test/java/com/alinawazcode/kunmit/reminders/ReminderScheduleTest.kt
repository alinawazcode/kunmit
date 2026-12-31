package com.alinawazcode.kunmit.reminders

import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class ReminderScheduleTest {
    private val zone = ZoneId.of("Asia/Karachi")

    @Test fun schedulesTodayBeforeSelectedTime() {
        val now = ZonedDateTime.of(2027, 1, 1, 12, 0, 0, 0, zone)
        assertEquals(ZonedDateTime.of(2027, 1, 1, 13, 0, 0, 0, zone).toInstant().toEpochMilli(),
            nextReminder(now, LocalTime.of(13, 0)))
    }

    @Test fun schedulesTomorrowAtOrAfterSelectedTime() {
        val now = ZonedDateTime.of(2027, 1, 1, 13, 0, 0, 0, zone)
        assertEquals(ZonedDateTime.of(2027, 1, 2, 13, 0, 0, 0, zone).toInstant().toEpochMilli(),
            nextReminder(now, LocalTime.of(13, 0)))
    }
}
