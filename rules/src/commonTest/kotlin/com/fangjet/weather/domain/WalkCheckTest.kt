package com.fangjet.weather.domain

import com.fangjet.weather.util.PavementBand
import com.fangjet.weather.util.WindForce
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Same cases as iOS's WalkCheckTests. */
class WalkCheckTest {
    private val default = PetWeatherThresholds.DEFAULT

    private fun check(
        slot: HourlySlot,
        feelsLikeC: Double? = null,
        conditionNow: String? = null,
        darkNow: Boolean = false,
        thresholds: PetWeatherThresholds = default,
        windForceNow: WindForce? = null,
        gustForceNow: WindForce? = null,
        hasDog: Boolean = true,
    ) = walkCheckFor(
        slot,
        thresholds,
        feelsLikeC = feelsLikeC,
        conditionNow = conditionNow,
        windForceNow = windForceNow,
        gustForceNow = gustForceNow,
        darkNow = darkNow,
        hasDog = hasDog,
    )

    // --- the verdict ---

    @Test
    fun `a mild clear hour is great with nothing in the way`() {
        val result = check(slot())
        assertEquals(WalkLevel.GREAT, result.level)
        assertNull(result.reason)
        assertTrue(result.isWalkable)
    }

    @Test
    fun `wind climbs the scale from a near gale to hurricane force`() {
        // Metres per second in the middle of Beaufort 7, 8, 10 and 12.
        assertEquals(WalkLevel.WAIT, check(slot(wind = 15.0)).level)
        assertEquals(WalkLevel.POTTY_ONLY, check(slot(wind = 19.0)).level)
        assertEquals(WalkLevel.STAY_IN, check(slot(wind = 26.0)).level)
        assertEquals(WalkLevel.DANGER, check(slot(wind = 35.0)).level)
        assertEquals(WalkReason.Wind(WindForce.HURRICANE), check(slot(wind = 35.0)).reason)
        assertEquals(WalkLevel.GREAT, check(slot(wind = 8.0)).level)
    }

    @Test
    fun `air follows the remote config band and names the pollutant`() {
        assertEquals(WalkLevel.GREAT, check(slot(airBand = 1)).level)
        assertEquals(WalkLevel.FINE, check(slot(airBand = 2)).level)
        assertTrue(check(slot(airBand = 2)).isWalkable)
        val smoky = check(slot(airBand = 3, pollutant = AirQuality.Pollutant.FINE_PARTICLES))
        assertEquals(WalkLevel.POTTY_ONLY, smoky.level)
        assertEquals(WalkReason.Air(3, AirQuality.Pollutant.FINE_PARTICLES), smoky.reason)
        assertEquals(WalkLevel.STAY_IN, check(slot(airBand = 5)).level)

        val laxer = default.copy(badAirBand = 4)
        assertEquals(WalkLevel.FINE, check(slot(airBand = 3), thresholds = laxer).level)
        assertEquals(WalkLevel.POTTY_ONLY, check(slot(airBand = 4), thresholds = laxer).level)
    }

    @Test
    fun `pavement goes from a wait to keeping pets inside`() {
        assertEquals(WalkLevel.WAIT, check(slot(pavement = 43.0)).level)
        assertEquals(WalkLevel.POTTY_ONLY, check(slot(pavement = 54.0)).level)
        assertEquals(WalkLevel.STAY_IN, check(slot(pavement = 60.0)).level)
        assertEquals(WalkReason.Pavement(PavementBand.DANGEROUS), check(slot(pavement = 60.0)).reason)
        assertEquals(WalkLevel.GREAT, check(slot(pavement = 35.0)).level)
    }

    @Test
    fun `heat and cold are a wait outside the comfort range and potty breaks past the pet limits`() {
        assertEquals(WalkLevel.WAIT, check(slot(), feelsLikeC = 28.0).level)
        assertEquals(WalkLevel.POTTY_ONLY, check(slot(), feelsLikeC = 31.0).level)
        assertEquals(WalkLevel.WAIT, check(slot(), feelsLikeC = 2.0).level)
        assertEquals(WalkLevel.POTTY_ONLY, check(slot(), feelsLikeC = -2.0).level)
        assertEquals(WalkReason.Cold, check(slot(), feelsLikeC = -2.0).reason)
    }

    @Test
    fun `thunderstorms now keep pets inside and rain is a wait`() {
        assertEquals(WalkLevel.STAY_IN, check(slot(), conditionNow = "Thunderstorm").level)
        assertEquals(WalkReason.Storms(likely = true), check(slot(), conditionNow = "Thunderstorm").reason)
        assertEquals(WalkLevel.WAIT, check(slot(), conditionNow = "Drizzle").level)
        assertEquals(WalkLevel.STAY_IN, check(slot(rain = 70, icon = "11d")).level)
        assertEquals(WalkLevel.WAIT, check(slot(rain = 40, icon = "11d")).level)
    }

    @Test
    fun `likely rain goes by the chance as shown`() {
        // 55% shows as 60%: rain. 54% shows as 50%: maybe rain.
        assertEquals(WalkReason.Rain(likely = true), check(slot(rain = 55, icon = "10d")).reason)
        assertEquals(WalkReason.Rain(likely = false), check(slot(rain = 54, icon = "10d")).reason)
        assertEquals(WalkReason.Storms(likely = true), check(slot(rain = 55, icon = "11d")).reason)
        assertEquals(WalkLevel.STAY_IN, check(slot(rain = 55, icon = "11d")).level)
        assertEquals(WalkReason.Storms(likely = false), check(slot(rain = 54, icon = "11d")).reason)
    }

    @Test
    fun `the walk limit goes by the chance as shown`() {
        val limit30 = default.copy(maxRainChancePercent = 30)
        // 25% shows as 30% and meets the limit; 24% shows as 20% and doesn't.
        assertEquals(WalkReason.Rain(likely = false), check(slot(rain = 25, icon = "10d"), thresholds = limit30).reason)
        assertNull(check(slot(rain = 24, icon = "10d"), thresholds = limit30).reason)
        // 5% shows as nothing: no rain, even with the limit at 5.
        assertNull(check(slot(rain = 5, icon = "10d"), thresholds = default.copy(maxRainChancePercent = 5)).reason)
    }

    @Test
    fun `the shown chance is nothing under 10 and otherwise the nearest 10`() {
        assertEquals(0, slot(rain = 5).shownRainChance)
        assertEquals(0, slot(rain = 9).shownRainChance)
        assertEquals(10, slot(rain = 10).shownRainChance)
        assertEquals(30, slot(rain = 25).shownRainChance)
        assertEquals(20, slot(rain = 24).shownRainChance)
        assertEquals(60, slot(rain = 55).shownRainChance)
        assertEquals(50, slot(rain = 54).shownRainChance)
    }

    @Test
    fun `dark is a wait`() {
        assertEquals(WalkReason.Dark, check(slot(icon = "01n")).reason)
        assertEquals(WalkLevel.WAIT, check(slot(), darkNow = true).level)
    }

    @Test
    fun `rain comes before warm pavement at the same level`() {
        // Nairobi on 11-07: drizzle, and pavement getting hot in the sun between showers.
        assertEquals(WalkReason.Rain(likely = true), check(slot(pavement = 43.0), conditionNow = "Drizzle").reason)
    }

    @Test
    fun `the worst factor leads and heat comes before air before cold`() {
        val result = check(slot(airBand = 3, wind = 15.0), feelsLikeC = 31.0)
        assertEquals(WalkReason.Heat, result.reason)
        assertEquals(WalkLevel.POTTY_ONLY, result.air?.level)
        assertEquals(listOf(WalkLevel.POTTY_ONLY, WalkLevel.POTTY_ONLY, WalkLevel.WAIT), result.factors.map { it.level })
        assertEquals(WalkReason.Wind(WindForce.STORM), check(slot(airBand = 3, wind = 26.0)).reason)
    }

    // --- fixes from the 11-07 review ---

    @Test
    fun `now's wind comes from the current reading not the forecast hour`() {
        // The Wind tile shows the reading: a hurricane under a calmer hour, and calm under a gale.
        assertEquals(WalkLevel.DANGER, check(slot(wind = 26.0), windForceNow = WindForce.HURRICANE).level)
        assertEquals(WalkLevel.GREAT, check(slot(wind = 19.0), windForceNow = WindForce.GENTLE_BREEZE).level)
        assertEquals(
            WalkRating.DANGER,
            walkAdviceFor(
                18.0,
                listOf(slot(wind = 26.0)),
                utcOffsetSeconds = 0,
                nowEpochSeconds = start,
                windForceNow = WindForce.HURRICANE,
            )?.rating,
        )
    }

    @Test
    fun `hurricane force gusts are a danger`() {
        assertEquals(WalkLevel.DANGER, check(slot(wind = 19.0), gustForceNow = WindForce.HURRICANE).level)
        assertEquals(WalkReason.Wind(WindForce.HURRICANE), check(slot(wind = 19.0), gustForceNow = WindForce.HURRICANE).reason)
        // Lesser gusts are left to the Wind tile.
        assertEquals(WalkLevel.POTTY_ONLY, check(slot(wind = 19.0), gustForceNow = WindForce.STORM).level)
    }

    // --- warnings about later ---

    private val start = 1_762_516_800L

    private fun aheadAdvice(
        later: HourlySlot,
        hours: Int = 3,
        now: HourlySlot = slot(),
        conditionNow: String? = null,
        hasDog: Boolean = true,
    ) = walkAdviceFor(
        18.0,
        listOf(now.copy(epochSeconds = start), later.copy(epochSeconds = start + hours * 3600L)),
        utcOffsetSeconds = 0,
        nowEpochSeconds = start,
        conditionNow = conditionNow,
        hasDog = hasDog,
    )!!

    @Test
    fun `hurricane force wind in the next few hours is a warning not the verdict on now`() {
        val advice = aheadAdvice(slot("4 PM", wind = 35.0))
        assertEquals(WalkWarning.Hurricane("4 PM"), advice.warning)
        // Great now stays great: the hour under way has a breeze.
        assertEquals(WalkRating.GREAT, advice.rating)
        assertTrue(advice.now.factors.none { it.level == WalkLevel.DANGER })
        assertTrue(advice.isDanger)
        // Later today, beyond 6 hours, still counts, as the morning briefing warned of it (now is
        // noon UTC, so 9 PM).
        assertEquals(WalkWarning.Hurricane("9 PM"), aheadAdvice(slot("9 PM", wind = 35.0), hours = 9).warning)
        // Tomorrow, beyond 6 hours, isn't news yet; within 6 hours it is, even after midnight.
        assertNull(aheadAdvice(slot("2 AM", wind = 35.0), hours = 14).warning)
        // Storms keep the 6 hours: later today isn't news yet.
        assertNull(aheadAdvice(slot("9 PM", rain = 80, icon = "11d"), hours = 9).warning)
        assertEquals(WalkWarning.Storms("6 PM"), aheadAdvice(slot("6 PM", rain = 80, icon = "11d"), hours = 6).warning)
        val late = start + 10 * 3600L
        val overnight =
            walkAdviceFor(
                18.0,
                listOf(slot(epoch = late), slot("1 AM", wind = 35.0, epoch = late + 3 * 3600L)),
                utcOffsetSeconds = 0,
                nowEpochSeconds = late,
            )
        assertEquals(WalkWarning.Hurricane("1 AM"), overnight?.warning)
        // An hour without a time never counts.
        val untimed =
            walkAdviceFor(18.0, listOf(slot(epoch = start), slot("4 PM", wind = 35.0)), utcOffsetSeconds = 0, nowEpochSeconds = start)
        assertNull(untimed?.warning)
    }

    @Test
    fun `likely storms ahead are a warning unless storms are already here`() {
        val storms = slot("4 PM", rain = 80, icon = "11d")
        assertEquals(WalkWarning.Storms("4 PM"), aheadAdvice(storms).warning)
        assertFalse(aheadAdvice(storms).isDanger)
        assertNull(aheadAdvice(storms, conditionNow = "Thunderstorm").warning)
        // A chance of storms under 60% is only maybe.
        assertNull(aheadAdvice(slot("4 PM", rain = 40, icon = "11d")).warning)
        // Hurricane force wind wins over storms.
        assertEquals(WalkWarning.Hurricane("4 PM"), aheadAdvice(storms.copy(windSpeed = 35.0)).warning)
    }

    @Test
    fun `the slot rules for warnings`() {
        assertTrue(isHurricaneForce(slot(wind = 35.0)))
        assertFalse(isHurricaneForce(slot(wind = 30.0)))
        // The chance as the hourly strip shows it: 55% shows as 60%, 54% as 50%.
        assertTrue(hasLikelyStorms(slot(rain = 55, icon = "11d"), default))
        assertFalse(hasLikelyStorms(slot(rain = 54, icon = "11d"), default))
        assertFalse(hasLikelyStorms(slot(rain = 90, icon = "10d"), default))
    }

    @Test
    fun `drizzle now under an hour of likely thunderstorms is storms`() {
        val result = check(slot(rain = 80, icon = "11d"), conditionNow = "Drizzle")
        assertEquals(WalkReason.Storms(likely = true), result.reason)
        assertEquals(WalkLevel.STAY_IN, result.level)
        // A wetter forecast that's no worse leaves what's happening now.
        assertEquals(WalkReason.Rain(likely = true), check(slot(rain = 80, icon = "10d"), conditionNow = "Drizzle").reason)
    }

    @Test
    fun `air quality switched off leaves the air out`() {
        val off = default.copy(airQualityEnabled = false)
        val smoky = slot(airBand = 4, pollutant = AirQuality.Pollutant.FINE_PARTICLES)
        assertNull(check(smoky, thresholds = off).air)
        assertEquals(WalkLevel.GREAT, check(smoky, thresholds = off).level)
        assertFalse(smoky.hasBadAirForWalking(off))
        assertTrue(smoky.hasBadAirForWalking(default))
    }

    @Test
    fun `isWalkable agrees with the check`() {
        listOf(slot(), slot(airBand = 2), slot(pavement = 49.0), slot(wind = 15.0), slot(rain = 40), slot(icon = "01n")).forEach {
            assertEquals(check(it).isWalkable, isWalkableHour(it, default))
        }
    }

    @Test
    fun `advice for a reading takes now from the reading`() {
        // A hurricane in the reading, under a calm forecast hour: the reading is what's happening.
        val reading =
            CurrentWeather(
                cityName = "Austin",
                utcOffsetSeconds = -6 * 3_600,
                conditionMain = "Clear",
                description = "Clear sky",
                iconCode = "01d",
                temperature = 18.0,
                feelsLike = 18.0,
                tempMin = 10.0,
                tempMax = 20.0,
                humidityPercent = 50,
                pressureHpa = 1013,
                windSpeed = 35.0,
                windDeg = 90,
                visibilityMeters = 10_000,
                cloudPercent = 0,
                units = WeatherUnits.METRIC,
            )
        val start = 1_762_516_800L
        val day =
            DayForecast(
                dateLabel = "Fri, Nov 7",
                conditionMain = "Clear",
                description = "clear",
                iconCode = "01d",
                temperature = 18.0,
                feelsLike = 18.0,
                tempMin = 10.0,
                tempMax = 20.0,
                units = WeatherUnits.METRIC,
                hourlySlots = listOf(slot(epoch = start), slot("4 PM", epoch = start + 3600)),
            )
        assertEquals(WalkRating.DANGER, walkAdviceForReading(reading, listOf(day), default, start)?.rating)
        // Noon UTC is 6 AM in Austin: morning by the reading's offset, not UTC's.
        assertTrue(walkAdviceForReading(reading, listOf(day), default, start)!!.isMorning)
        assertNull(walkAdviceForReading(reading, emptyList(), default, start))
    }

    @Test
    fun `advice for a reading cached before a clock change uses the offset in force now`() {
        // London, cached on Sat 25 Oct 2025 in BST (UTC+1); now it's Sun 26 Oct at 11:30 GMT.
        val reading =
            CurrentWeather(
                cityName = "London",
                utcOffsetSeconds = 3_600,
                conditionMain = "Clear",
                description = "Clear sky",
                iconCode = "01d",
                temperature = 12.0,
                feelsLike = 12.0,
                tempMin = 8.0,
                tempMax = 14.0,
                humidityPercent = 60,
                pressureHpa = 1013,
                windSpeed = 2.0,
                windDeg = 90,
                visibilityMeters = 10_000,
                cloudPercent = 0,
                units = WeatherUnits.METRIC,
            )
        val now = 1_761_478_200L
        val hour = now - 1_800
        val day =
            DayForecast(
                dateLabel = "Sun, Oct 26",
                conditionMain = "Clear",
                description = "clear",
                iconCode = "01d",
                temperature = 12.0,
                feelsLike = 12.0,
                tempMin = 8.0,
                tempMax = 14.0,
                units = WeatherUnits.METRIC,
                // The hour under way is 11 AM in London's own time, as the forecast grouped it.
                hourlySlots =
                    listOf(
                        slot("11 AM", epoch = hour).copy(localHour = 11),
                        slot("12 PM", epoch = hour + 3_600).copy(localHour = 12),
                    ),
            )
        // 11:30 is morning; by the cached offset it would be 12:30.
        assertTrue(walkAdviceForReading(reading, listOf(day), default, now)!!.isMorning)
    }

    @Test
    fun `the walk card shows with a dog and a danger warning for everyone`() {
        assertTrue(walkCardShown(WalkAdvice(WalkRating.OKAY, "4 PM"), hasDog = true, walkCardEnabled = true))
        assertFalse(walkCardShown(WalkAdvice(WalkRating.OKAY, "4 PM"), hasDog = true, walkCardEnabled = false))
        assertTrue(walkCardShown(WalkAdvice(WalkRating.DANGER, null), hasDog = false, walkCardEnabled = false))
        assertTrue(
            walkCardShown(
                WalkAdvice(WalkRating.GREAT, null, warning = WalkWarning.Hurricane("6 PM")),
                hasDog = false,
                walkCardEnabled = false,
            ),
        )
        assertFalse(
            walkCardShown(WalkAdvice(WalkRating.GREAT, null, warning = WalkWarning.Storms("6 PM")), hasDog = true, walkCardEnabled = false),
        )
    }

    // --- helpers ---

    /** A metric hour at 3 PM, 18C, clear and calm unless told otherwise. */
    private fun slot(
        label: String = "3 PM",
        rain: Int = 0,
        icon: String = "01d",
        pavement: Double? = null,
        airBand: Int? = null,
        pollutant: AirQuality.Pollutant? = null,
        wind: Double = 1.0,
        epoch: Long? = null,
    ) = HourlySlot(
        timeLabel = label,
        iconCode = icon,
        description = "clear",
        temperature = 18.0,
        feelsLike = 18.0,
        windSpeed = wind,
        windDeg = 0,
        humidity = 50,
        pressure = 1013,
        units = WeatherUnits.METRIC,
        precipitationChance = rain,
        pavementTemperature = pavement,
        localHour = if (label == "3 PM") 15 else 16,
        epochSeconds = epoch,
        // The lowest US index in the band.
        airQuality =
            airBand?.let {
                AirQuality(
                    AirQuality.Scale.US.bandEdges[it]
                        .toInt() + if (it == 0) 0 else 1,
                    AirQuality.Scale.US,
                    pollutant,
                )
            },
    )
}
