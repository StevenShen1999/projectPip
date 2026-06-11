package com.pip.workout.ui

import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration
import kotlin.time.Instant

fun formatClock(totalSeconds: Long): String {
    val s = totalSeconds.coerceAtLeast(0)
    val minutes = s / 60
    val seconds = s % 60
    return "$minutes:${seconds.toString().padStart(2, '0')}"
}

fun formatRemaining(remaining: Duration): String {
    // Ceil to whole seconds so the display reaches 0 exactly when the segment ends.
    val ms = remaining.inWholeMilliseconds
    return formatClock((ms + 999) / 1000)
}

fun formatSeconds(seconds: Int): String =
    if (seconds >= 60) formatClock(seconds.toLong()) else "${seconds}s"

fun formatDateTime(epochMs: Long): String {
    val dt = Instant.fromEpochMilliseconds(epochMs).toLocalDateTime(TimeZone.currentSystemDefault())
    val month = (dt.month.ordinal + 1).toString().padStart(2, '0')
    val day = dt.day.toString().padStart(2, '0')
    val hour = dt.hour.toString().padStart(2, '0')
    val minute = dt.minute.toString().padStart(2, '0')
    return "${dt.year}-$month-$day $hour:$minute"
}
