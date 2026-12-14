package com.games.poppuzzle.ui.game

import com.games.poppuzzle.ads.RewardType
import com.games.poppuzzle.ads.InterstitialPolicy
import com.games.poppuzzle.cloud.SaveData
import com.games.poppuzzle.core.Board
import com.games.poppuzzle.core.Level
import com.games.poppuzzle.data.LevelSource
import com.games.poppuzzle.data.ProgressStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GameControllerTest {

    /** Fase N: um movimento da vitória (tubo 2 -> tubo 0). */
    private class FakeLevels : LevelSource {
        override fun level(number: Int) = Level(
            number = number,
            par = 1,
            board = Board.of(listOf(0, 0, 0), listOf(1, 1, 1, 1), listOf(0), emptyList()),
        )
    }

    private class FakeProgress(
        override var currentLevel: Int = 1,
        override var colorBlind: Boolean = false,
        override var haptics: Boolean = true,
        override var music: Boolean = true,
        override var adsRemoved: Boolean = false,
    ) : ProgressStore

    private val progress = FakeProgress()
    private val controller = GameController(FakeLevels(), progress)
    private val state get() = controller.state.value

    @Test
    fun startsAtSavedLevel() {
        val c = GameController(FakeLevels(), FakeProgress(currentLevel = 7))
        assertEquals(7, c.state.value.levelNumber)
    }

    @Test
    fun tapNonEmptyTube_selectsIt_tapAgain_deselects() {
        controller.onTubeTapped(0)
        assertEquals(0, state.selected)
        controller.onTubeTapped(0)
        assertNull(state.selected)
    }

    @Test
    fun tapEmptyOrCompleteTubeFirst_isInvalid() {
        controller.onTubeTapped(3)
        assertNull(state.selected)
        assertEquals(3, state.invalidTap?.tube)
        controller.onTubeTapped(1)
        assertEquals(1, state.invalidTap?.tube)
    }

    @Test
    fun invalidDestination_shakes_andKeepsSelection() {
        controller.onTubeTapped(2) // seleciona a bola 0
        controller.onTubeTapped(1) // tubo cheio
        assertEquals(2, state.selected)
        assertEquals(1, state.invalidTap?.tube)
        assertEquals(0, state.moves)
    }

    @Test
    fun winningMove_finishesLevel_savesProgress_andGivesStars() {
        controller.onTubeTapped(2)
        controller.onTubeTapped(0)
        assertTrue(state.isWon)
        assertEquals(3, state.stars)
        assertEquals(2, progress.currentLevel)
        assertEquals(MoveEvent(state.lastMove!!.id, 2, 0, 0), state.lastMove)
        assertEquals(0, state.completedTube?.tube)
        assertFalse(state.extraTubeAvailable)
    }

    @Test
    fun tapsAfterWin_areIgnored() {
        controller.onTubeTapped(2)
        controller.onTubeTapped(0)
        controller.onTubeTapped(1)
        assertNull(state.selected)
    }

    @Test
    fun nextLevel_loadsFollowingLevel() {
        controller.onTubeTapped(2)
        controller.onTubeTapped(0)
        controller.nextLevel()
        assertEquals(2, state.levelNumber)
        assertFalse(state.isWon)
        assertEquals(0, state.moves)
    }

    @Test
    fun undo_revertsMove() {
        controller.onTubeTapped(2)
        controller.onTubeTapped(3) // move para o tubo vazio
        assertEquals(1, state.moves)
        controller.undo()
        assertEquals(0, state.moves)
        assertEquals(2, state.undosLeft)
    }

    @Test
    fun rewards_extraTube_moreUndos_andSkip() {
        controller.grantReward(RewardType.EXTRA_TUBE)
        assertEquals(5, state.board.size)
        assertFalse(state.extraTubeAvailable)

        controller.grantReward(RewardType.MORE_UNDOS)
        assertEquals(6, state.undosLeft)

        controller.grantReward(RewardType.SKIP_LEVEL)
        assertEquals(2, state.levelNumber)
        assertEquals(2, progress.currentLevel)
    }

    @Test
    fun skip_appearsAfterTwoRestarts() {
        controller.restart()
        assertFalse(state.canSkip)
        controller.restart()
        assertTrue(state.canSkip)
    }

    @Test
    fun play_resumesLevelInProgress() {
        controller.onTubeTapped(2)
        controller.onTubeTapped(3)
        controller.play()
        assertEquals(1, state.moves)
    }

    @Test
    fun settings_arePersisted() {
        controller.setColorBlind(true)
        controller.setHaptics(false)
        assertTrue(progress.colorBlind)
        assertFalse(progress.haptics)
        assertTrue(state.colorBlind)
        assertNotNull(state)
    }

    @Test
    fun music_isPersisted_andStartsFromSavedValue() {
        controller.setMusic(false)
        assertFalse(progress.music)
        assertFalse(state.music)
        val again = GameController(FakeLevels(), FakeProgress(music = false))
        assertFalse(again.state.value.music)
    }

    @Test
    fun challengeFlag_followsTheLevel() {
        // a fase falsa começa com um tubo vazio só, então conta como desafio
        assertTrue(state.isChallenge)
        controller.nextLevel()
        assertTrue(state.isChallenge)
    }

    @Test
    fun interstitial_onlyAfterAWin_followingThePolicy() {
        val policy = com.games.poppuzzle.ads.InterstitialPolicy(everyLevels = 1, startLevel = 1, clock = { 0L })
        val c = GameController(FakeLevels(), FakeProgress(), policy)
        assertFalse(c.shouldShowInterstitial()) // fase não vencida
        c.onTubeTapped(2)
        c.onTubeTapped(0)
        assertTrue(c.shouldShowInterstitial())
        c.onInterstitialShown()
        c.nextLevel()
        assertFalse(c.shouldShowInterstitial())
    }

    @Test
    fun interstitial_skippedRightAfterRewarded() {
        val policy = com.games.poppuzzle.ads.InterstitialPolicy(everyLevels = 1, startLevel = 1, clock = { 0L })
        val c = GameController(FakeLevels(), FakeProgress(), policy)
        c.grantReward(RewardType.EXTRA_TUBE)
        c.onTubeTapped(2)
        c.onTubeTapped(0)
        assertFalse(c.shouldShowInterstitial())
    }

    @Test
    fun stars_followPar() {
        assertEquals(3, GameController.starsFor(10, 10))
        assertEquals(2, GameController.starsFor(15, 10))
        assertEquals(1, GameController.starsFor(16, 10))
    }

    // ---- Remover anúncios -------------------------------------------------------------

    private fun winLevel(c: GameController) { c.onTubeTapped(2); c.onTubeTapped(0) }

    @Test
    fun adsRemoved_neverShowsInterstitial() {
        val p = FakeProgress(currentLevel = 5)
        val c = GameController(FakeLevels(), p, InterstitialPolicy(everyLevels = 1, startLevel = 1, minIntervalMs = 0, rewardedCooldownMs = 0, clock = { 1_000_000L }))
        c.play(); winLevel(c)
        assertTrue(c.shouldShowInterstitial())
        p.adsRemoved = true
        assertFalse(c.shouldShowInterstitial())
    }

    // ---- Salvamento na nuvem ----------------------------------------------------------

    @Test
    fun cloudAhead_restoresLevelAndSettings() {
        val p = FakeProgress(currentLevel = 3)
        val c = GameController(FakeLevels(), p)
        val result = c.applyCloudSave(SaveData(level = 40, colorBlind = true, haptics = false, music = false))
        assertEquals(40, result.level)
        assertEquals(40, p.currentLevel)
        assertEquals(40, c.state.value.levelNumber)
        assertTrue(c.state.value.colorBlind)
        assertFalse(p.music)
    }

    @Test
    fun cloudBehind_keepsDeviceAndReturnsItForUpload() {
        val p = FakeProgress(currentLevel = 30)
        val c = GameController(FakeLevels(), p)
        val result = c.applyCloudSave(SaveData(level = 12, colorBlind = true, haptics = true, music = true))
        assertEquals(30, result.level)
        assertEquals(30, p.currentLevel)
        assertFalse(p.colorBlind)
        assertEquals(c.currentSave(), result)
    }
}
