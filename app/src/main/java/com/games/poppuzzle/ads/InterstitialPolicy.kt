package com.games.poppuzzle.ads

/**
 * Regra do intersticial (spec 001, US5). Kotlin puro, sem Android, para ser testada.
 *
 * O anúncio aparece quando o jogador toca em "Próxima fase", desde que:
 * - a fase concluída seja a [startLevel] ou depois;
 * - o jogador tenha passado [everyLevels] fases desde o último intersticial;
 * - tenham passado pelo menos [minIntervalMs] desde o último intersticial;
 * - o jogador não tenha assistido um premiado nos últimos [rewardedCooldownMs];
 * - o jogador não tenha comprado "remover anúncios".
 */
class InterstitialPolicy(
    private val everyLevels: Int = 3,
    private val startLevel: Int = 5,
    private val minIntervalMs: Long = 90_000,
    private val rewardedCooldownMs: Long = 60_000,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private var levelsSinceLast = 0
    private var lastInterstitialAt: Long? = null
    private var lastRewardedAt: Long? = null

    init {
        require(everyLevels >= 1)
    }

    /** Chamar a cada fase vencida (pular fase por anúncio não conta). */
    fun onLevelCompleted() {
        levelsSinceLast++
    }

    fun onRewardedWatched() {
        lastRewardedAt = clock()
    }

    fun onInterstitialShown() {
        levelsSinceLast = 0
        lastInterstitialAt = clock()
    }

    /** Decide na hora do toque em "Próxima fase". [completedLevel] é a fase recém-vencida. */
    fun shouldShow(completedLevel: Int, adsRemoved: Boolean = false): Boolean {
        if (adsRemoved) return false
        if (completedLevel < startLevel) return false
        if (levelsSinceLast < everyLevels) return false
        val now = clock()
        lastInterstitialAt?.let { if (now - it < minIntervalMs) return false }
        lastRewardedAt?.let { if (now - it < rewardedCooldownMs) return false }
        return true
    }
}
