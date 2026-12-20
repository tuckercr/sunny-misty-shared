package com.fangjet.weather.domain

import com.fangjet.weather.domain.AirQuality.Pollutant
import com.fangjet.weather.domain.AirQuality.Scale
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

class AirQualityTest {
    private fun us(index: Int) = AirQuality(index, Scale.US, null)

    private fun european(index: Int) = AirQuality(index, Scale.EUROPEAN, null)

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `US bands change above each breakpoint`() {
        assertEquals(
            listOf(0, 0, 1, 1, 2, 2, 3, 3, 4, 4, 5, 5),
            listOf(0, 50, 51, 100, 101, 150, 151, 200, 201, 300, 301, 500).map { us(it).band },
        )
    }

    @Test
    fun `European bands change every twenty`() {
        assertEquals(
            listOf(0, 0, 1, 1, 2, 2, 3, 3, 4, 4, 5),
            listOf(0, 20, 21, 40, 41, 60, 61, 80, 81, 100, 101).map { european(it).band },
        )
    }

    @Test
    fun `bar position splits the bar into six equal bands`() {
        assertEquals(0.0, us(0).barPosition, 0.001)
        assertEquals(1.0 / 12, us(25).barPosition, 0.001)
        assertEquals(2.0 / 6, us(100).barPosition, 0.001)
        assertEquals(1.5 / 6, european(30).barPosition, 0.001)
        assertEquals(1.0, us(900).barPosition, 0.001)
    }

    @Test
    fun `European cities use the European scale`() {
        assertEquals(Scale.EUROPEAN, Scale.forTimeZone("Europe/London"))
        assertEquals(Scale.US, Scale.forTimeZone("America/New_York"))
        assertEquals(Scale.US, Scale.forTimeZone(null))
    }

    @Test
    fun `smoke and city air stay fine particles`() {
        assertEquals(false, AirQuality.isDusty(117.0, 127.0)) // Lahore's smoke
        assertEquals(false, AirQuality.isDusty(98.0, 204.0)) // New Delhi
        assertEquals(true, AirQuality.isDusty(128.0, 561.0)) // Kuwait City's dust
        assertEquals(false, AirQuality.isDusty(5.0, 30.0)) // too little to call
        assertEquals(false, AirQuality.isDusty(null, 300.0))
    }

    @Test
    fun `air quality is cached with the forecast`() {
        val slot =
            HourlySlot(
                "1 AM",
                "01n",
                "clear",
                10.0,
                10.0,
                1.0,
                0,
                50,
                1013,
                WeatherUnits.METRIC,
                airQuality = AirQuality(120, Scale.EUROPEAN, Pollutant.OZONE),
            )

        assertEquals(slot, json.decodeFromString(HourlySlot.serializer(), json.encodeToString(HourlySlot.serializer(), slot)))
    }
}
