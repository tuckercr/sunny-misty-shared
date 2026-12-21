package com.fangjet.weather.domain

import kotlin.test.Test
import kotlin.test.assertTrue

class RulesVersionTest {
    @Test
    fun `the version comes from the build`() {
        // 1.2.3 for a release (-PrulesVersion), 0.1.0-SNAPSHOT for a local build.
        assertTrue(Regex("""\d+\.\d+\.\d+(-SNAPSHOT)?""").matches(RulesVersion.NAME), RulesVersion.NAME)
    }
}
