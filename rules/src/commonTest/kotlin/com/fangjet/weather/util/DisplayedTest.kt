package com.fangjet.weather.util

import kotlin.test.Test
import kotlin.test.assertEquals

class DisplayedTest {
    @Test
    fun `any wind angle gives a compass point`() {
        assertEquals(0, windDirectionIndex(0))
        assertEquals(2, windDirectionIndex(90))
        assertEquals(7, windDirectionIndex(337))
        assertEquals(0, windDirectionIndex(360))
        assertEquals(2, windDirectionIndex(450))
        assertEquals(6, windDirectionIndex(-90))
        assertEquals(0, windDirectionIndex(-10))
    }

    @Test
    fun `an offset no zone uses is clamped not thrown`() {
        // 25 hours: clamped to +18.
        assertEquals(localDateTime(0L, MAX_OFFSET_SECONDS), localDateTime(0L, 25 * 3_600))
        assertEquals(localDateTime(0L, -MAX_OFFSET_SECONDS), localDateTime(0L, -25 * 3_600))
    }
}
