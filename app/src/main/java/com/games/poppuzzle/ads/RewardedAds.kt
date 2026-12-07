package com.games.poppuzzle.ads

import android.app.Activity

/**
 * Anúncio premiado. O jogo só conhece esta interface; a implementação com AdMob
 * entra na Fase 4 sem mexer nas telas nem no ViewModel.
 */
interface RewardedAds {
    /** Há um anúncio carregado e pronto para mostrar. */
    fun isReady(): Boolean

    /** Mostra o anúncio e chama [onRewarded] só se o jogador assistir até o fim. */
    fun show(activity: Activity, type: RewardType, onRewarded: () -> Unit)
}

/** Versão provisória para desenvolvimento: entrega a recompensa na hora, sem anúncio. */
class InstantRewardedAds : RewardedAds {
    override fun isReady(): Boolean = true

    override fun show(activity: Activity, type: RewardType, onRewarded: () -> Unit) {
        onRewarded()
    }
}
