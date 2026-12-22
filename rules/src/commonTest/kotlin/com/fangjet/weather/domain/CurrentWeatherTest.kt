package com.fangjet.weather.domain

import kotlinx.datetime.TimeZone
import kotlinx.datetime.offsetIn
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.time.Clock

class CurrentWeatherTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `known offset is used as is`() {
        assertEquals(-14_400, weather(utcOffsetSeconds = -14_400).offsetSeconds)
    }

    @Test
    fun `cache written before the offset existed falls back to the device zone not UTC`() {
        // A reading as caches before the offset wrote it: no utcOffsetSeconds key at all.
        val old =
            json
                .encodeToString(CurrentWeather.serializer(), weather(utcOffsetSeconds = 3_600))
                .replace(",\"utcOffsetSeconds\":3600", "")
        assertFalse("utcOffsetSeconds" in old)
        val decoded = json.decodeFromString(CurrentWeather.serializer(), old)

        assertNull(decoded.utcOffsetSeconds)
        val deviceOffset =
            Clock.System
                .now()
                .offsetIn(TimeZone.currentSystemDefault())
                .totalSeconds
        assertEquals(deviceOffset, decoded.offsetSeconds)
    }

    private fun weather(utcOffsetSeconds: Int? = null) =
        CurrentWeather(
            cityName = "New York",
            conditionMain = "Clear",
            description = "clear sky",
            iconCode = "01d",
            temperature = 20.0,
            feelsLike = 20.0,
            tempMin = 18.0,
            tempMax = 22.0,
            humidityPercent = 50,
            pressureHpa = 1013,
            windSpeed = 3.0,
            windDeg = 90,
            visibilityMeters = 10_000,
            cloudPercent = 0,
            units = WeatherUnits.METRIC,
            utcOffsetSeconds = utcOffsetSeconds,
        )

    @Test
    fun `an offset no zone uses counts as unknown`() {
        val deviceOffset = weather().offsetSeconds
        assertEquals(deviceOffset, weather(utcOffsetSeconds = 90_000).offsetSeconds)
        assertEquals(50_400, weather(utcOffsetSeconds = 50_400).offsetSeconds)
    }
}
