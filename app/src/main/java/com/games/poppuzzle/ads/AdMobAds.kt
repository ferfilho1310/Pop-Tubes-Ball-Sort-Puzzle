package com.games.poppuzzle.ads

import com.games.poppuzzle.observability.Diagnostics
import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Toast
import com.games.poppuzzle.R
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback

private const val TAG = "AdMobAds"

/** Espera antes de tentar carregar de novo depois de uma falha (cresce até 2 min). */
private fun retryDelayMs(failures: Int): Long = (5_000L shl failures.coerceAtMost(5)).coerceAtMost(120_000L)

/**
 * Intersticial do AdMob. Mantém sempre um anúncio pré-carregado para a próxima vez.
 * Se não houver anúncio pronto na hora, o jogo segue sem esperar.
 */
class AdMobInterstitialAds(context: Context, private val adUnitId: String) : InterstitialAds {

    private val appContext = context.applicationContext
    private val handler = Handler(Looper.getMainLooper())
    private var ad: InterstitialAd? = null
    private var loading = false
    private var failures = 0

    fun preload() {
        if (ad != null || loading) return
        loading = true
        InterstitialAd.load(appContext, adUnitId, AdRequest.Builder().build(), object : InterstitialAdLoadCallback() {
            override fun onAdLoaded(loaded: InterstitialAd) {
                ad = loaded
                loading = false
                failures = 0
            }

            override fun onAdFailedToLoad(error: LoadAdError) {
                Log.i(TAG, "Intersticial não carregou: ${error.message}")
                Diagnostics.log("$TAG: " + "Intersticial não carregou: ${error.message}")
                loading = false
                handler.postDelayed({ preload() }, retryDelayMs(failures++))
            }
        })
    }

    override fun show(activity: Activity, onFinished: () -> Unit) {
        val current = ad
        if (current == null) {
            onFinished()
            preload()
            return
        }
        ad = null
        current.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                onFinished()
                preload()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                Log.i(TAG, "Intersticial não abriu: ${error.message}")
                Diagnostics.log("$TAG: " + "Intersticial não abriu: ${error.message}")
                onFinished()
                preload()
            }
        }
        current.show(activity)
    }
}

/**
 * Anúncio premiado do AdMob. A recompensa só é entregue quando o SDK confirma que o
 * jogador assistiu até o fim ([onRewarded]).
 */
class AdMobRewardedAds(context: Context, private val adUnitId: String) : RewardedAds {

    private val appContext = context.applicationContext
    private val handler = Handler(Looper.getMainLooper())
    private var ad: RewardedAd? = null
    private var loading = false
    private var failures = 0

    fun preload() {
        if (ad != null || loading) return
        loading = true
        RewardedAd.load(appContext, adUnitId, AdRequest.Builder().build(), object : RewardedAdLoadCallback() {
            override fun onAdLoaded(loaded: RewardedAd) {
                ad = loaded
                loading = false
                failures = 0
            }

            override fun onAdFailedToLoad(error: LoadAdError) {
                Log.i(TAG, "Premiado não carregou: ${error.message}")
                Diagnostics.log("$TAG: " + "Premiado não carregou: ${error.message}")
                loading = false
                handler.postDelayed({ preload() }, retryDelayMs(failures++))
            }
        })
    }

    override fun isReady(): Boolean = ad != null

    override fun show(activity: Activity, type: RewardType, onRewarded: () -> Unit) {
        val current = ad ?: run {
            Toast.makeText(activity, R.string.reward_unavailable, Toast.LENGTH_SHORT).show()
            preload()
            return
        }
        ad = null
        current.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() = preload()
            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                Log.i(TAG, "Premiado não abriu: ${error.message}")
                Diagnostics.log("$TAG: " + "Premiado não abriu: ${error.message}")
                preload()
            }
        }
        current.show(activity) { onRewarded() }
    }
}

/** Para quando não há bloco de intersticial configurado: nunca mostra nada. */
class NoInterstitialAds : InterstitialAds {
    override fun show(activity: Activity, onFinished: () -> Unit) = onFinished()
}
