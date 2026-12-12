package com.games.poppuzzle.observability

import com.games.poppuzzle.analytics.GameEventsTest.RecordingLogger
import org.junit.Assert.assertEquals
import org.junit.Test

class BreadcrumbAnalyticsTest {

    private class RecordingCrash : CrashReporter {
        val keys = mutableMapOf<String, String>()
        val logs = mutableListOf<String>()
        override fun setKey(key: String, value: String) { keys[key] = value }
        override fun log(message: String) { logs += message }
        override fun record(error: Throwable) = Unit
    }

    @Test
    fun forwardsEventsAndLeavesBreadcrumbs() {
        val analytics = RecordingLogger()
        val crash = RecordingCrash()
        val logger = BreadcrumbAnalytics(analytics, crash)

        logger.log("level_start", mapOf("level" to 12L))
        logger.log("app_open")
        logger.setUserProperty("max_level", "010-024")

        assertEquals(listOf("level_start", "app_open"), analytics.names())
        assertEquals(listOf("level_start {level=12}", "app_open"), crash.logs)
        assertEquals("12", crash.keys["level"])
        assertEquals("010-024", crash.keys["max_level"])
        assertEquals("010-024", analytics.props["max_level"])
    }

    @Test
    fun diagnosticsUsesInstalledReporter() {
        val crash = RecordingCrash()
        Diagnostics.reporter = crash
        Diagnostics.log("ads: x")
        Diagnostics.setKey("version", 3)
        Diagnostics.reporter = NoCrashReporter
        assertEquals(listOf("ads: x"), crash.logs)
        assertEquals("3", crash.keys["version"])
    }
}
