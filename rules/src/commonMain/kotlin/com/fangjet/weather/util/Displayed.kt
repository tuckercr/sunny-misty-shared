package com.fangjet.weather.util

import com.fangjet.weather.domain.WeatherUnits

// How values are rounded and bucketed for display. The words and number formats stay in each app.

/**
 * A chance of rain as shown: nothing under 10%, where it's noise (most dry hours forecast 1%), and
 * otherwise to the nearest 10%, like Apple and Google Weather, since the forecast isn't more precise.
 */
fun displayedRainChance(percent: Int): Int? = if (percent < 10) null else (percent + 5) / 10 * 10

/** A speed that would show as 0 (whole mph, or m/s to one decimal): written as a plain 0, with no direction. */
fun isCalmWind(
    speed: Double,
    units: WeatherUnits,
): Boolean = speed < (if (units == WeatherUnits.IMPERIAL) 0.5 else 0.05)

/** The compass point a wind comes from, 0 (N) to 7 (NW) clockwise, for any angle (-90 is W, 450 is E). */
fun windDirectionIndex(deg: Int): Int = ((deg.mod(360) + 22) / 45) % 8
