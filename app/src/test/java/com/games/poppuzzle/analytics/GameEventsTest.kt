package com.games.poppuzzle.analytics

import com.games.poppuzzle.ads.RewardType
import com.games.poppuzzle.core.Board
import com.games.poppuzzle.core.Level
import com.games.poppuzzle.data.LevelSource
import com.games.poppuzzle.data.ProgressStore
import com.games.poppuzzle.ui.game.GameController
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GameEventsTest {

    class RecordingLogger : AnalyticsLogger {
        val events = mutableListOf<Pair<String, Map<String, Any>>>()
        val props = mutableMapOf<String, String>()
        override fun log(event: String, params: Map<String, Any>) { events += event to params }
        override fun setUserProperty(name: String, value: String) { props[name] = value }
        fun names() = events.map { it.first }
    }

    /** Fase N: um movimento da vitória (tubo 2 -> tubo 0). */
    private class FakeLevels : LevelSource {
        override fun level(number: Int) = Level(
            number = number, par = 1,
            board = Board.of(listOf(0, 0, 0), listOf(1, 1, 1, 1), listOf(0), emptyList()),
        )
    }

    private class FakeProgress(override var currentLevel: Int = 1) : ProgressStore {
        override var colorBlind = false
        override var haptics = true
        override var music = true
        override var adsRemoved = false
    }

    private fun win(c: GameController) { c.onTubeTapped(2); c.onTubeTapped(0) }

    @Test
    fun playLogsLevelStartOnlyOnce() {
        val log = RecordingLogger()
        val c = GameController(FakeLevels(), FakeProgress(), analytics = log)
        c.play(); c.play()
        assertEquals(listOf("level_start"), log.names())
        assertEquals("level_1", log.events[0].second["level_name"])
    }

    @Test
    fun winningLogsLevelEndWithStarsAndMilestone() {
        val log = RecordingLogger()
        val c = GameController(FakeLevels(), FakeProgress(currentLevel = 10), analytics = log)
        c.play(); win(c)
        assertEquals(listOf("level_start", "level_end", "complete_level_10"), log.names())
        val end = log.events[1].second
        assertEquals(1L, end["success"]); assertEquals(3L, end["stars"]); assertEquals(1L, end["moves"])
        assertEquals("010-024", log.props["max_level"])
    }

    @Test
    fun replayingAnOldLevelDoesNotRepeatMilestone() {
        val log = RecordingLogger()
        val c = GameController(FakeLevels(), FakeProgress(currentLevel = 30), analytics = log)
        c.startLevel(10); win(c)
        assertTrue("complete_level_10" !in log.names())
        assertTrue("level_end" in log.names())
    }

    @Test
    fun nextLevelAndRewardsAreLogged() {
        val log = RecordingLogger()
        val c = GameController(FakeLevels(), FakeProgress(), analytics = log)
        c.play(); win(c); c.nextLevel()
        c.grantReward(RewardType.EXTRA_TUBE)
        c.restart()
        c.setMusic(false)
        assertEquals(
            listOf("level_start", "level_end", "level_start", "reward_earned", "level_restart", "setting_changed"),
            log.names(),
        )
        assertEquals("extra_tube", log.events[3].second["reward_type"])
        assertEquals(2L, log.events[2].second["level"])
    }

    @Test
    fun skipLevelLogsRewardThenNewStart() {
        val log = RecordingLogger()
        val c = GameController(FakeLevels(), FakeProgress(), analytics = log)
        c.play(); c.grantReward(RewardType.SKIP_LEVEL)
        assertEquals(listOf("level_start", "reward_earned", "level_start"), log.names())
    }

    @Test
    fun maxLevelBuckets() {
        assertEquals("001-009", GameEvents.maxLevelBucket(1))
        assertEquals("100-249", GameEvents.maxLevelBucket(150))
        assertEquals("1000+", GameEvents.maxLevelBucket(1500))
    }
}
