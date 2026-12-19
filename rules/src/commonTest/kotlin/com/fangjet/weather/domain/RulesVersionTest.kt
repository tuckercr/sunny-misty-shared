package com.fangjet.weather.domain

import kotlin.test.Test
import kotlin.test.assertTrue

class RulesVersionTest {
    @Test
    fun versionIsSet() {
        assertTrue(RulesVersion.NAME.isNotBlank())
    }
}
