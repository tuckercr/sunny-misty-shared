package com.fangjet.weather.util

import kotlinx.datetime.FixedOffsetTimeZone
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.UtcOffset
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

// A city's local time from epoch seconds and its UTC offset, the way every rule reads it: each
// city in its own time zone, whatever the phone's.

/**
 * The widest UTC offset there is (±18 hours). A bad offset from a corrupt cache or response is
 * clamped to it rather than thrown, which on iOS would end the app.
 */
const val MAX_OFFSET_SECONDS = 18 * 3_600

/** The date and time of [epochSeconds] in the city's time ([utcOffsetSeconds]). */
fun localDateTime(
    epochSeconds: Long,
    utcOffsetSeconds: Int,
): LocalDateTime =
    Instant
        .fromEpochSeconds(epochSeconds)
        .toLocalDateTime(FixedOffsetTimeZone(UtcOffset(seconds = utcOffsetSeconds.coerceIn(-MAX_OFFSET_SECONDS, MAX_OFFSET_SECONDS))))

/** The date of [epochSeconds] in the city's time ([utcOffsetSeconds]). */
fun localDate(
    epochSeconds: Long,
    utcOffsetSeconds: Int,
): LocalDate = localDateTime(epochSeconds, utcOffsetSeconds).date
