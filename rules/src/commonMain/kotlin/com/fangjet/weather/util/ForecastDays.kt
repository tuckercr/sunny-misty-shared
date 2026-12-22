package com.fangjet.weather.util

import com.fangjet.weather.domain.CurrentWeather
import com.fangjet.weather.domain.DayForecast
import kotlin.math.abs

// Today's forecast and its high and low, as the screen and the notifications both find them. Same
// as iOS's `isDay(of:in:)` and `TodayDetails.highLow`.

/**
 * Whether this is the day of [epochSeconds] in the city's time ([utcOffsetSeconds]): by its hours'
 * timestamps, or, for a forecast cached before they were recorded, by its label. [legacyLabel] is
 * the label that day would have, written as the app wrote it (its own locale and pattern); without
 * one, such a forecast matches no day.
 *
 * The day is read at the offset its own hours were grouped in: a forecast cached across a clock
 * change keeps the reading's old offset, which would put a day's midnight on the day before.
 */
fun DayForecast.isDayOf(
    epochSeconds: Long,
    utcOffsetSeconds: Int,
    legacyLabel: String? = null,
): Boolean {
    val first = hourlySlots.firstOrNull { it.epochSeconds != null }
    val start = first?.epochSeconds ?: return legacyLabel != null && dateLabel == legacyLabel
    val offset = dayOffset(start, first.localHour, utcOffsetSeconds)
    return localDate(start, offset) == localDate(epochSeconds, offset)
}

/** The forecast for the day of [epochSeconds] in the city's time; null beyond the forecast. */
fun List<DayForecast>.dayOf(
    epochSeconds: Long,
    utcOffsetSeconds: Int,
    legacyLabel: String? = null,
): DayForecast? = firstOrNull { it.isDayOf(epochSeconds, utcOffsetSeconds, legacyLabel) }

/**
 * The UTC offset an hour was grouped at, from its own local hour: [utcOffsetSeconds] moved by the
 * hour or two a clock change put between them. Without a local hour, [utcOffsetSeconds].
 */
internal fun dayOffset(
    epochSeconds: Long,
    localHour: Int?,
    utcOffsetSeconds: Int,
): Int {
    if (localHour == null) return utcOffsetSeconds
    val hourAtOffset = ((epochSeconds + utcOffsetSeconds).mod(SECONDS_PER_DAY) / SECONDS_PER_HOUR).toInt()
    var hours = localHour - hourAtOffset
    if (hours > 12) hours -= 24
    if (hours < -12) hours += 24
    // A clock change moves the offset by an hour (two at most); anything more means the hour
    // wasn't written in the city's time, so the reading's offset stands.
    return if (abs(hours) <= MAX_CLOCK_CHANGE_HOURS) utcOffsetSeconds + hours * SECONDS_PER_HOUR.toInt() else utcOffsetSeconds
}

private const val MAX_CLOCK_CHANGE_HOURS = 2
private const val SECONDS_PER_HOUR = 3_600L
private const val SECONDS_PER_DAY = 86_400L

/**
 * Today's high and low: today's forecast, widened to take in the temperature now. OpenWeather's
 * current `temp_max`/`temp_min` are the spread across nearby stations at this moment, not the day's
 * range, so they're only the fallback until today's forecast is in. The hero and the morning
 * briefing both give these.
 */
fun todayHighLow(
    weather: CurrentWeather,
    today: DayForecast?,
): Pair<Double, Double> =
    if (today == null) {
        weather.tempMax to weather.tempMin
    } else {
        maxOf(today.tempMax, weather.temperature) to minOf(today.tempMin, weather.temperature)
    }
