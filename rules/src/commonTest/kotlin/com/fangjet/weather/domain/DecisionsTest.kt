package com.fangjet.weather.domain

import com.fangjet.weather.util.forecastAsCurrent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** The differences between the two apps settled in DECISIONS.md, one test each. */
class DecisionsTest {
    private fun slot(
        icon: String = "10d",
        feelsLike: Double = 15.0,
        epoch: Long = 1_000_000L,
        units: WeatherUnits = WeatherUnits.METRIC,
    ) = HourlySlot(
        timeLabel = "3 PM",
        iconCode = icon,
        description = "rain",
        temperature = feelsLike,
        feelsLike = feelsLike,
        windSpeed = 2.0,
        windDeg = 0,
        humidity = 60,
        pressure = 1015,
        units = units,
        epochSeconds = epoch,
    )

    @Test
    fun `7 the forecast standing in for an old reading has no gust`() {
        val old =
            CurrentWeather(
                cityName = "Knoxville",
                conditionMain = "Clear",
                description = "clear",
                iconCode = "01d",
                temperature = 10.0,
                feelsLike = 10.0,
                tempMin = 5.0,
                tempMax = 15.0,
                humidityPercent = 50,
                pressureHpa = 1015,
                windSpeed = 3.0,
                windDeg = 0,
                visibilityMeters = 10_000,
                cloudPercent = 0,
                units = WeatherUnits.METRIC,
                utcOffsetSeconds = 0,
                observedAtEpochSeconds = 1_000_000L - 4 * 3600,
                windGust = 20.0,
            )
        val day =
            DayForecast(
                dateLabel = "Mon",
                conditionMain = "Rain",
                description = "rain",
                iconCode = "10d",
                temperature = 15.0,
                feelsLike = 15.0,
                tempMin = 10.0,
                tempMax = 18.0,
                units = WeatherUnits.METRIC,
                hourlySlots = listOf(slot(epoch = 1_000_000L - 600)),
            )
        val shown = assertNotNull(forecastAsCurrent(old, listOf(day), 1_000_000L))
        assertNull(shown.windGust)
    }

    @Test
    fun `12 null captions or decorations keep the theme`() {
        val json = """[{"id":"t","dates":{"type":"fixed","month":1,"day":1},
            "colors":{"heroDay":"#112233","heroNight":"#112233","inkDay":"#112233","inkNight":"#112233","cardLight":"#112233","cardDark":"#112233"},
            "captions":{"day":null},"decorations":null}]"""
        val themes = assertNotNull(SeasonalThemes.parse(json))
        assertEquals(1, themes.size)
        assertEquals(emptyList(), themes[0].captions.day)
    }

    @Test
    fun `13 a colour must be six hex digits`() {
        val json = """[{"id":"t","dates":{"type":"fixed","month":1,"day":1},
            "colors":{"heroDay":"#-12345","heroNight":"#112233","inkDay":"#112233","inkNight":"#112233","cardLight":"#112233","cardDark":"#112233"}}]"""
        assertNull(SeasonalThemes.parse(json))
    }

    @Test
    fun `14 the mood in a forecast hour comes from its icon and feels-like`() {
        assertEquals(PetMood.RAIN, petMoodForHour(slot(icon = "10d")))
        assertEquals(PetMood.NIGHT, petMoodForHour(slot(icon = "03n", feelsLike = 15.0)))
        assertEquals(PetMood.HOT, petMoodForHour(slot(icon = "01d", feelsLike = 95.0, units = WeatherUnits.IMPERIAL)))
    }

    @Test
    fun `4 the walk card needs a dog and the switch and a danger shows for everyone`() {
        val okay = WalkAdvice(WalkRating.OKAY, "4 PM")
        assertEquals(true, walkCardShown(okay, hasDog = true, walkCardEnabled = true))
        assertEquals(false, walkCardShown(okay, hasDog = false, walkCardEnabled = true))
        assertEquals(false, walkCardShown(okay, hasDog = true, walkCardEnabled = false))
        assertEquals(true, walkCardShown(WalkAdvice(WalkRating.DANGER, null), hasDog = false, walkCardEnabled = false))
    }

    @Test
    fun `8 a UV peak from an hour without a time is today's`() {
        val untimed =
            HourlySlot(
                timeLabel = "1 PM",
                iconCode = "01d",
                description = "clear",
                temperature = 25.0,
                feelsLike = 25.0,
                windSpeed = 1.0,
                windDeg = 0,
                humidity = 40,
                pressure = 1015,
                units = WeatherUnits.METRIC,
                uvIndex = 8.2,
            )
        assertEquals(
            com.fangjet.weather.util.UvLine
                .PeakToday(8),
            com.fangjet.weather.util
                .uvLine(untimed, 0L, hasDog = true),
        )
    }
}
