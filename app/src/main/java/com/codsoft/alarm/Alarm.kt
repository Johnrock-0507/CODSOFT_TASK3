package com.codsoft.alarm

import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

data class Alarm(val id: Int, val hour: Int, val minute: Int, val tone: String = "", val enabled: Boolean = true,
    val name: String = "", val daily: Boolean = false) {
    fun timeText() = "%02d:%02d".format(hour, minute)
}

/** Next moment strictly after [now] at which the clock reads hour:minute. */
fun nextTrigger(now: ZonedDateTime, hour: Int, minute: Int): ZonedDateTime {
    var day = now.toLocalDate()
    var at = day.atTime(hour, minute).atZone(now.zone).truncatedTo(ChronoUnit.MINUTES)
    while (!at.isAfter(now)) {
        day = day.plusDays(1)
        at = day.atTime(hour, minute).atZone(now.zone)
    }
    return at
}
