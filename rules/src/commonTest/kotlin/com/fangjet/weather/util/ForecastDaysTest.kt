package com.fangjet.weather.util

import com.fangjet.weather.domain.DayForecast
import com.fangjet.weather.domain.HourlySlot
import com.fangjet.weather.domain.WeatherUnits
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ForecastDaysTest {
    private val est = -5 * 3_600
    private val hour = 3_600L

    // Sun 14 Mar 2027 in New York: clocks go forward at 2 AM, from EST (-5 h) to EDT (-4 h).
    private val satMidnightEst = 1_804_914_000L // Sat 13 Mar 00:00 EST
    private val sunMidnightEst = satMidnightEst + 24 * hour // Sun 14 Mar 00:00 EST
    private val monMidnightEdt = sunMidnightEst + 23 * hour // Mon 15 Mar 00:00 EDT
    private val tueMidnightEdt = monMidnightEdt + 24 * hour

    private fun slot(
        epoch: Long?,
        localHour: Int?,
    ) = HourlySlot(
        timeLabel = "12 AM",
        iconCode = "01d",
        description = "clear",
        temperature = 10.0,
        feelsLike = 10.0,
        windSpeed = 1.0,
        windDeg = 0,
        humidity = 50,
        pressure = 1015,
        units = WeatherUnits.METRIC,
        localHour = localHour,
        epochSeconds = epoch,
    )

    private fun day(
        label: String,
        tempMax: Double,
        vararg slots: HourlySlot,
    ) = DayForecast(
        dateLabel = label,
        conditionMain = "Clear",
        description = "clear",
        iconCode = "01d",
        temperature = 10.0,
        feelsLike = 10.0,
        tempMin = 0.0,
        tempMax = tempMax,
        units = WeatherUnits.METRIC,
        hourlySlots = slots.toList(),
    )

    @Test
    fun `after the clocks go forward a day is still found by its own hours`() {
        // Cached on Saturday at EST; Monday and Tuesday were grouped in EDT.
        val forecast =
            listOf(
                day("Sat", 1.0, slot(satMidnightEst, 0)),
                day("Sun", 2.0, slot(sunMidnightEst, 0)),
                day("Mon", 3.0, slot(monMidnightEdt, 0)),
                day("Tue", 4.0, slot(tueMidnightEdt, 0)),
            )
        val mondayBriefing = monMidnightEdt + 8 * hour + 30 * 60
        assertEquals(3.0, forecast.dayOf(mondayBriefing, est)?.tempMax)
        assertEquals(4.0, forecast.dayOf(tueMidnightEdt + 12 * hour, est)?.tempMax)
        assertEquals(2.0, forecast.dayOf(sunMidnightEst + 12 * hour, est)?.tempMax)
    }

    @Test
    fun `hours without a local hour use the reading's offset`() {
        val forecast = listOf(day("Sat", 1.0, slot(satMidnightEst, null)))
        assertTrue(forecast[0].isDayOf(satMidnightEst + 23 * hour, est))
        assertFalse(forecast[0].isDayOf(satMidnightEst + 24 * hour, est))
    }

    @Test
    fun `an old forecast without hour times matches by the label the app gives`() {
        val old = day("Di., 4. Nov.", 5.0, slot(null, null))
        assertTrue(old.isDayOf(0L, 0, legacyLabel = "Di., 4. Nov."))
        assertFalse(old.isDayOf(0L, 0, legacyLabel = "Mi., 5. Nov."))
        assertNull(listOf(old).dayOf(0L, 0))
    }

    @Test
    fun `a local hour far from the reading's offset is ignored`() {
        // Hours labelled in UTC for a city at UTC-10: no clock change does that, so -10 stands.
        val day = day("Mon", 1.0, slot(1_767_268_800L, 12)) // Thu 1 Jan 2026 12:00 UTC
        assertFalse(day.isDayOf(1_767_268_800L - 4 * hour, -10 * 3_600)) // 08:00 UTC is still 31 Dec there
        assertTrue(day.isDayOf(1_767_268_800L, -10 * 3_600))
    }
}
