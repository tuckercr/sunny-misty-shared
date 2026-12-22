package com.fangjet.weather.util

import com.fangjet.weather.domain.DayForecast
import com.fangjet.weather.domain.QuarterHour
import com.fangjet.weather.domain.WeatherUnits
import kotlin.test.Test
import kotlin.test.assertEquals

class NextRainTest {
    private val start = 1_704_067_200L // a quarter-hour boundary

    private fun quarters(
        vararg mm: Double,
        snow: Boolean = false,
    ) = mm.mapIndexed { i, amount -> QuarterHour(start + i * 900L, amount, if (snow && amount > 0) 1.0 else 0.0) }

    @Test
    fun `dry for the next 2 hours says nothing`() {
        assertEquals(null, nextRain(quarters(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0), start))
    }

    @Test
    fun `traces under 0_1 mm don't count`() {
        assertEquals(null, nextRain(quarters(0.0, 0.05, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0), start))
    }

    @Test
    fun `dry now and wet later is when it starts`() {
        assertEquals(NextRain.Starting(start + 3 * 900, false), nextRain(quarters(0.0, 0.0, 0.0, 0.4, 1.0, 0.2, 0.0, 0.0), start))
    }

    @Test
    fun `rain beyond 2 hours isn't mentioned`() {
        assertEquals(null, nextRain(quarters(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 1.0), start))
    }

    @Test
    fun `the stop after rain starts is found even with few quarters left`() {
        // Only 3 quarters from the start: too few for nextRain, but the last is dry.
        val left = quarters(0.0, 0.0, 0.0, 0.0, 0.0, 0.5, 0.5, 0.0)
        assertEquals(null, nextRain(left, start + 5 * 900))
        assertEquals(start + 7 * 900, rainStop(left, start + 5 * 900))
        // Wet to the end of what's left: no stop.
        assertEquals(null, rainStop(quarters(0.0, 0.0, 0.0, 0.0, 0.0, 0.5, 0.5, 0.5), start + 5 * 900))
        // With the whole 2 hours left, the same stop nextRain gives.
        val full = quarters(0.5, 0.5, 0.0, 0.3, 0.0, 0.0, 0.0, 0.0)
        assertEquals((nextRain(full, start) as NextRain.Stopping).epochSeconds, rainStop(full, start))
    }

    @Test
    fun `wet now stops at the first 30 dry minutes not a short gap`() {
        // A 15-minute gap at quarter 2, then dry from quarter 4.
        assertEquals(NextRain.Stopping(start + 4 * 900, false), nextRain(quarters(0.5, 0.5, 0.0, 0.3, 0.0, 0.0, 0.0, 0.0), start))
    }

    @Test
    fun `wet now and dry only at the last quarter still stops`() {
        assertEquals(NextRain.Stopping(start + 7 * 900, false), nextRain(quarters(0.5, 0.5, 0.5, 0.5, 0.5, 0.5, 0.5, 0.0), start))
    }

    @Test
    fun `wet throughout keeps on`() {
        assertEquals(NextRain.Continuing(false), nextRain(quarters(0.5, 0.5, 0.5, 0.5, 0.5, 0.5, 0.5, 0.5), start))
    }

    @Test
    fun `snow is named as snow`() {
        assertEquals(NextRain.Starting(start + 900, true), nextRain(quarters(0.0, 0.4, 0.4, 0.4, 0.0, 0.0, 0.0, 0.0, snow = true), start))
    }

    @Test
    fun `it reads from the quarter in progress`() {
        // 20 minutes in: the first quarter is over, so the rain in the second is "now".
        val now = start + 20 * 60
        assertEquals(NextRain.Stopping(start + 3 * 900, false), nextRain(quarters(0.0, 0.5, 0.5, 0.0, 0.0, 0.0, 0.0, 0.0), now))
    }

    @Test
    fun `a forecast with under an hour left says nothing`() {
        assertEquals(null, nextRain(quarters(0.0, 0.0, 0.4), start))
    }

    private fun forecast(quarters: List<QuarterHour>) =
        listOf(DayForecast("", "Clouds", "", "03d", 10.0, 10.0, 5.0, 15.0, WeatherUnits.METRIC, quarterHours = quarters))

    @Test
    fun `rain now goes by the quarter in progress in the WMO steps`() {
        assertEquals(RainNow(false, RainIntensity.LIGHT), rainNow(forecast(quarters(0.6, 0.0, 0.0, 0.0)), start))
        assertEquals(RainNow(false, RainIntensity.MODERATE), rainNow(forecast(quarters(1.9, 0.0, 0.0, 0.0)), start))
        assertEquals(RainNow(true, RainIntensity.HEAVY), rainNow(forecast(quarters(2.0, 0.0, 0.0, 0.0, snow = true)), start))
    }

    @Test
    fun `no rain now when it's dry now or there's too little forecast`() {
        assertEquals(null, rainNow(forecast(quarters(0.0, 1.0, 1.0, 1.0)), start))
        assertEquals(null, rainNow(forecast(quarters(1.0, 1.0)), start))
    }

    @Test
    fun `a dry last quarter isn't a stop when the forecast after the window is wet`() {
        // Wet for seven quarters, dry in the window's last, wet again just after it.
        assertEquals(
            NextRain.Continuing(false),
            nextRain(quarters(0.5, 0.5, 0.5, 0.5, 0.5, 0.5, 0.5, 0.0, 0.5, 0.5), start),
        )
        // Dry after it too: it stops at the last quarter.
        assertEquals(
            NextRain.Stopping(start + 7 * 900, false),
            nextRain(quarters(0.5, 0.5, 0.5, 0.5, 0.5, 0.5, 0.5, 0.0, 0.0, 0.0), start),
        )
    }
}
