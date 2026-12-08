package com.games.poppuzzle.ads

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InterstitialPolicyTest {

    private var now = 1_000_000L
    private val policy = InterstitialPolicy(clock = { now })

    /** Simula o jogador vencendo as fases [from]..[to] e devolve em quais o anúncio apareceria. */
    private fun play(from: Int, to: Int, secondsPerLevel: Long = 60): List<Int> {
        val shown = ArrayList<Int>()
        for (level in from..to) {
            now += secondsPerLevel * 1000
            policy.onLevelCompleted()
            if (policy.shouldShow(level)) {
                policy.onInterstitialShown()
                shown.add(level)
            }
        }
        return shown
    }

    @Test
    fun showsEveryThreeLevels_startingAtLevelFive() {
        assertTrue(play(1, 14) == listOf(5, 8, 11, 14))
    }

    @Test
    fun neverBeforeLevelFive() {
        assertTrue(play(1, 4).isEmpty())
    }

    @Test
    fun waitsNinetySecondsBetweenAds_evenAfterThreeLevels() {
        // jogador muito rápido: 20 s por fase
        val shown = play(1, 13, secondsPerLevel = 20)
        // depois do primeiro (fase 5), precisa de 3 fases E 90 s: com 20 s por fase isso só fecha 5 fases depois
        assertTrue(shown.toString(), shown == listOf(5, 10))
    }

    @Test
    fun skipsRightAfterARewardedAd() {
        play(1, 4)
        policy.onLevelCompleted()
        policy.onRewardedWatched()
        assertFalse(policy.shouldShow(5))
        now += 61_000
        assertTrue(policy.shouldShow(5))
    }

    @Test
    fun neverWhenAdsWereRemoved() {
        play(1, 10)
        assertFalse(policy.shouldShow(11, adsRemoved = true))
    }
}
