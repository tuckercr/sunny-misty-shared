package com.fangjet.weather.domain

/**
 * A time the walk card names. Most come from an hour of the forecast, which carries its own label
 * ("4 PM"); a time from the 15-minute forecast ("2:45 PM") comes as epoch seconds, and each app
 * writes it in the city's time, the way its hourly labels read.
 */
sealed interface TimeLabel {
    /** An hour's own label, as the hourly strip shows it. */
    data class Slot(
        val label: String,
    ) : TimeLabel

    /** A clock time, in epoch seconds, for the app to write in the city's time ([utcOffsetSeconds]). */
    data class Clock(
        val epochSeconds: Long,
        val utcOffsetSeconds: Int,
    ) : TimeLabel
}
