package com.games.poppuzzle.ads

import android.app.Activity
import android.widget.Toast

/**
 * Anúncio intersticial. A implementação com AdMob entra na Fase 4 sem mexer nas telas.
 */
interface InterstitialAds {
    /** Mostra o anúncio (se houver um carregado) e chama [onFinished] quando ele fechar ou se não houver anúncio. */
    fun show(activity: Activity, onFinished: () -> Unit)
}

/**
 * Versão provisória: não mostra anúncio, só um aviso rápido de teste,
 * para dar para conferir a frequência enquanto o AdMob não entra.
 */
class TestInterstitialAds : InterstitialAds {
    override fun show(activity: Activity, onFinished: () -> Unit) {
        Toast.makeText(activity, "[Teste] Anúncio intersticial", Toast.LENGTH_SHORT).show()
        onFinished()
    }
}
