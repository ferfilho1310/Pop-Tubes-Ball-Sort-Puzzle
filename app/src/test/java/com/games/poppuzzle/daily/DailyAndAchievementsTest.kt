package com.games.poppuzzle.daily

import com.games.poppuzzle.achievements.Achievement
import com.games.poppuzzle.analytics.GameEventsTest.RecordingLogger
import com.games.poppuzzle.cloud.SaveData
import com.games.poppuzzle.core.Board
import com.games.poppuzzle.core.Level
import com.games.poppuzzle.data.InMemoryStats
import com.games.poppuzzle.data.LevelSource
import com.games.poppuzzle.data.ProgressStore
import com.games.poppuzzle.reminders.ReminderPlanner
import com.games.poppuzzle.ui.game.GameController
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class DailyAndAchievementsTest {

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

    // ---- Dia e fase do dia -----------------------------------------------------------

    @Test
    fun dayClockUsesLocalMidnight() {
        val sp = TimeZone.getTimeZone("America/Sao_Paulo") // UTC-3
        val utcMidnight = 20_000L * 86_400_000L
        assertEquals(19_999L, DayClock.today(utcMidnight, sp))            // 21h do dia anterior em SP
        assertEquals(20_000L, DayClock.today(utcMidnight + 3 * 3_600_000L, sp))
    }

    @Test
    fun dailyLevelIsStableAndInRange() {
        val levels = (0L until 30L).map { DailyChallenge.levelFor(20_000L + it) }
        assertEquals(levels, (0L until 30L).map { DailyChallenge.levelFor(20_000L + it) })
        assertTrue(levels.all { it in 150 until 1350 })
        assertEquals(30, levels.toSet().size) // sem repetir no mês
    }

    // ---- Sequência ------------------------------------------------------------------

    @Test
    fun streakGrowsOnConsecutiveDaysAndResetsAfterAGap() {
        val s = InMemoryStats()
        assertEquals(1, DailyChallenge.complete(s, 100))
        assertEquals(1, DailyChallenge.complete(s, 100)) // mesmo dia não conta de novo
        assertEquals(2, DailyChallenge.complete(s, 101))
        assertEquals(3, DailyChallenge.complete(s, 102))
        assertEquals(3, DailyChallenge.currentStreak(s, 103)) // ainda dá tempo hoje
        assertEquals(0, DailyChallenge.currentStreak(s, 104)) // pulou um dia
        assertEquals(1, DailyChallenge.complete(s, 104))
        assertEquals(3, s.dailyBestStreak)
        assertEquals(4, s.dailyCompletions)
    }

    @Test
    fun dailyWinDoesNotTouchSavedLevelNorShowInterstitial() {
        val p = FakeProgress(currentLevel = 20)
        val stats = InMemoryStats()
        val log = RecordingLogger()
        val c = GameController(FakeLevels(), p, analytics = log, stats = stats)
        c.startDaily(500)
        assertTrue(c.state.value.isDaily)
        assertFalse(c.state.value.canSkip)
        win(c)
        assertEquals(20, p.currentLevel)
        assertFalse(c.shouldShowInterstitial())
        assertEquals(1, c.state.value.dailyStreak)
        assertTrue(c.isDailyDoneToday(500))
        assertEquals(listOf("daily_start", "daily_complete"), log.names())
        c.play() // volta para a fase normal salva
        assertFalse(c.state.value.isDaily)
        assertEquals(20, c.state.value.levelNumber)
    }

    // ---- Conquistas -----------------------------------------------------------------

    @Test
    fun achievementsFollowStats() {
        val stats = InMemoryStats(challengeWins = 10, threeStarWins = 49, dailyCompletions = 1, dailyBestStreak = 7)
        val got = Achievement.reached(levelsCleared = 120, stats = stats)
        assertEquals(
            setOf(
                Achievement.LEVEL_10, Achievement.LEVEL_50, Achievement.LEVEL_100, Achievement.CHALLENGE_10,
                Achievement.DAILY_FIRST, Achievement.DAILY_STREAK_7,
            ),
            got,
        )
    }

    @Test
    fun threeStarWinsAreCounted() {
        val stats = InMemoryStats()
        val c = GameController(FakeLevels(), FakeProgress(currentLevel = 8), stats = stats)
        c.play(); win(c)
        assertEquals(1, stats.threeStarWins)
    }

    // ---- Nuvem com os números novos -------------------------------------------------

    @Test
    fun mergeTakesMaxCountersAndLatestStreak() {
        val local = SaveData(level = 30, colorBlind = false, haptics = true, music = true,
            challengeWins = 5, threeStarWins = 9, dailyLastDay = 200, dailyStreak = 4, dailyBestStreak = 4, dailyCompletions = 6)
        val cloud = local.copy(level = 12, challengeWins = 7, threeStarWins = 2, dailyLastDay = 150, dailyStreak = 9,
            dailyBestStreak = 9, dailyCompletions = 10)
        val m = SaveData.merge(local, cloud)
        assertEquals(30, m.level)
        assertEquals(7, m.challengeWins)
        assertEquals(9, m.threeStarWins)
        assertEquals(200, m.dailyLastDay)
        assertEquals(4, m.dailyStreak)
        assertEquals(9, m.dailyBestStreak)
        assertEquals(10, m.dailyCompletions)
        assertEquals(m, SaveData.decode(m.encode()))
        // salvamento antigo (só os campos da 1.2) continua válido
        assertEquals(0, SaveData.decode("v=1;level=5;colorBlind=0;haptics=1;music=1")!!.dailyCompletions)
    }

    // ---- Lembretes ------------------------------------------------------------------

    @Test
    fun remindersStayBetween9And21() {
        val sp = TimeZone.getTimeZone("America/Sao_Paulo")
        fun at(hour: Int) = Calendar.getInstance(sp).apply {
            set(2026, Calendar.DECEMBER, 22, hour, 30, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        fun hourOf(ms: Long) = Calendar.getInstance(sp).apply { timeInMillis = ms }.get(Calendar.HOUR_OF_DAY)
        fun dayOf(ms: Long) = Calendar.getInstance(sp).apply { timeInMillis = ms }.get(Calendar.DAY_OF_MONTH)

        val afternoon = ReminderPlanner.times(at(15), sp)
        assertEquals(listOf(15, 15, 15), afternoon.map(::hourOf))
        assertEquals(listOf(23, 25, 29), afternoon.map(::dayOf))

        val lateNight = ReminderPlanner.times(at(23), sp)
        assertEquals(listOf(10, 10, 10), lateNight.map(::hourOf))
        assertEquals(listOf(24, 26, 30), lateNight.map(::dayOf))

        val earlyMorning = ReminderPlanner.times(at(6), sp)
        assertEquals(listOf(10, 10, 10), earlyMorning.map(::hourOf))
        assertEquals(listOf(23, 25, 29), earlyMorning.map(::dayOf))
    }
}
