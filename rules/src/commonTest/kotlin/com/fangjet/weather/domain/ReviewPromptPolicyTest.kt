package com.fangjet.weather.domain

import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * When to ask for a rating: the rule both apps share. Each app's own tests cover its Remote Config
 * values and which screens count as a happy moment.
 */
class ReviewPromptPolicyTest {
    private val zone = TimeZone.UTC
    private val hour = 3_600L

    // Mon 1 Jan 2024, 00:00 UTC, in epoch seconds.
    private val dayStart = 1_704_067_200L
    private val installed = (dayStart + 10 * hour) * 1_000
    private val on = ReviewPromptSettings.DEFAULT.copy(enabled = true)

    /** Epoch milliseconds, [days] after the 1st at [hours] o'clock. */
    private fun date(
        days: Double,
        hours: Int = 12,
    ): Long = (dayStart + hours * hour) * 1_000 + (days * 86_400_000).toLong()

    private fun shouldAsk(
        moment: ReviewPromptMoment = ReviewPromptMoment.GREAT_WALK,
        history: ReviewPromptHistory = ReviewPromptHistory(activeDays = 5),
        settings: ReviewPromptSettings = on,
        now: Long = date(7.0),
        version: String = "1.1",
        visit: ReviewPromptVisit = ReviewPromptVisit(),
    ): Boolean = ReviewPromptPolicy.shouldAsk(moment, history, settings, installed, now, version, visit, zone)

    // --- The rule ---

    @Test
    fun `asks someone who keeps coming back at a happy moment`() {
        assertTrue(shouldAsk())
        assertTrue(shouldAsk(moment = ReviewPromptMoment.PLEASANT_WEATHER))
    }

    @Test
    fun `off by default and when switched off`() {
        assertFalse(ReviewPromptSettings.DEFAULT.enabled)
        assertFalse(shouldAsk(settings = ReviewPromptSettings.DEFAULT))
    }

    @Test
    fun `waits for the days installed by the calendar`() {
        // Installed at 10 AM on the 1st: the 7th day after starts at midnight on the 8th.
        assertFalse(shouldAsk(now = date(6.0, hours = 23)))
        assertTrue(shouldAsk(now = date(7.0, hours = 0)))
    }

    @Test
    fun `never on the day of install even with no wait`() {
        val settings = on.copy(minDaysInstalled = 0)
        assertFalse(shouldAsk(settings = settings, now = date(0.0, hours = 23)))
        assertTrue(shouldAsk(settings = settings, now = date(1.0, hours = 0)))
    }

    @Test
    fun `waits for the active days`() {
        assertFalse(shouldAsk(history = ReviewPromptHistory(activeDays = 4)))
        assertTrue(shouldAsk(history = ReviewPromptHistory(activeDays = 5)))
    }

    @Test
    fun `only the moments switched on`() {
        val settings = on.copy(moments = setOf(ReviewPromptMoment.PLEASANT_WEATHER))
        assertFalse(shouldAsk(moment = ReviewPromptMoment.GREAT_WALK, settings = settings))
        assertTrue(shouldAsk(moment = ReviewPromptMoment.PLEASANT_WEATHER, settings = settings))
        assertFalse(shouldAsk(moment = ReviewPromptMoment.PLEASANT_WEATHER, settings = settings.copy(moments = emptySet())))
    }

    @Test
    fun `not after an interruption or from a notification`() {
        assertFalse(shouldAsk(visit = ReviewPromptVisit(interrupted = true)))
        assertFalse(shouldAsk(visit = ReviewPromptVisit(fromNotification = true)))
        assertTrue(shouldAsk(settings = on.copy(onNotificationOpen = true), visit = ReviewPromptVisit(fromNotification = true)))
    }

    @Test
    fun `once per version`() {
        val askedInThisVersion =
            ReviewPromptHistory(activeDays = 50, requests = 1, lastRequestAt = date(-300.0), lastRequestVersion = "1.1")
        assertFalse(shouldAsk(history = askedInThisVersion, now = date(7.0)))
        assertTrue(shouldAsk(history = askedInThisVersion, version = "1.2"))
        assertTrue(shouldAsk(history = askedInThisVersion, settings = on.copy(oncePerVersion = false)))
    }

    @Test
    fun `the cooldown between asks`() {
        val asked = ReviewPromptHistory(activeDays = 50, requests = 1, lastRequestAt = date(7.0), lastRequestVersion = "1.0")
        assertFalse(shouldAsk(history = asked, now = date(126.0)))
        assertTrue(shouldAsk(history = asked, now = date(127.0)))
    }

    @Test
    fun `the limit on asks in all`() {
        val three = ReviewPromptHistory(activeDays = 50, requests = 3, lastRequestAt = date(-400.0), lastRequestVersion = "1.0")
        assertFalse(shouldAsk(history = three))
        assertTrue(shouldAsk(history = three, settings = on.copy(maxRequests = 0)))
    }

    @Test
    fun `counts each calendar day once`() {
        var history = ReviewPromptHistory()
        history = ReviewPromptPolicy.recordingActiveDay(history, date(0.0, hours = 8), zone)
        history = ReviewPromptPolicy.recordingActiveDay(history, date(0.0, hours = 23), zone)
        history = ReviewPromptPolicy.recordingActiveDay(history, date(1.0, hours = 0), zone)
        history = ReviewPromptPolicy.recordingActiveDay(history, date(4.0), zone)
        assertEquals(3, history.activeDays)
        assertEquals(date(4.0, hours = 0), history.lastActiveDay)
    }

    @Test
    fun `moment names are the same as iOS's`() {
        assertEquals(listOf("great_walk", "pleasant_weather"), ReviewPromptMoment.entries.map { it.key })
    }

    @Test
    fun `a zone by its name and UTC for an unknown one`() {
        // 2025-01-15 23:30 UTC is already the 16th in Tokyo.
        val millis = 1_736_983_800_000L
        assertEquals(1L, ReviewPromptPolicy.days(millis - 3_600_000L * 12, millis, ReviewPromptPolicy.zone("Asia/Tokyo")))
        assertEquals(TimeZone.UTC, ReviewPromptPolicy.zone("Not/AZone"))
    }
}
