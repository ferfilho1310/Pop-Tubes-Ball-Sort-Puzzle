package com.games.poppuzzle.ads

import android.app.Activity

/**
 * Anúncio intersticial. Implementações: [AdMobInterstitialAds] (real) e [NoInterstitialAds].
 */
interface InterstitialAds {
    /** Mostra o anúncio (se houver um carregado) e chama [onFinished] quando ele fechar ou se não houver anúncio. */
    fun show(activity: Activity, onFinished: () -> Unit)
}
