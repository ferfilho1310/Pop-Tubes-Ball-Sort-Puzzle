package com.games.poppuzzle

import android.app.Application
import com.games.poppuzzle.ads.AdMobInterstitialAds
import com.games.poppuzzle.ads.AdMobRewardedAds
import com.games.poppuzzle.ads.AdsConsent
import com.games.poppuzzle.ads.InstantRewardedAds
import com.games.poppuzzle.ads.InterstitialAds
import com.games.poppuzzle.ads.NoInterstitialAds
import com.games.poppuzzle.ads.RewardedAds
import com.games.poppuzzle.analytics.AnalyticsLogger
import com.games.poppuzzle.audio.MusicPlayer
import com.games.poppuzzle.billing.PlayRemoveAdsBilling
import com.games.poppuzzle.billing.RemoveAdsBilling
import com.games.poppuzzle.cloud.CloudSave
import com.games.poppuzzle.cloud.NoCloudSave
import com.games.poppuzzle.cloud.PlayGamesCloud
import com.games.poppuzzle.data.AssetLevelSource
import com.games.poppuzzle.data.LevelSource
import com.games.poppuzzle.data.ProgressStore
import com.games.poppuzzle.data.PlayerStats
import com.games.poppuzzle.data.SharedPrefsPlayerStats
import com.games.poppuzzle.data.SharedPrefsProgressStore
import com.games.poppuzzle.observability.FirebaseObservability

/** Dependências do app, criadas uma vez. Substitui um framework de DI enquanto o app é pequeno. */
class AppContainer(app: Application, analyticsLogger: AnalyticsLogger) {
    val levels: LevelSource = AssetLevelSource(app)
    val progress: ProgressStore = SharedPrefsProgressStore(app)
    val stats: PlayerStats = SharedPrefsPlayerStats(app)
    val music: MusicPlayer = MusicPlayer(app)
    val adsConsent = AdsConsent(app)

    /** Google Analytics for Firebase, com trilha no Crashlytics (ou NoAnalytics sem google-services.json). */
    val analytics: AnalyticsLogger = analyticsLogger

    // IDs vêm de app/build.gradle.kts (debug usa sempre os IDs de teste do Google).
    private val admobInterstitial = BuildConfig.ADMOB_INTERSTITIAL_ID.takeIf { it.isNotBlank() }
        ?.let { AdMobInterstitialAds(app, it) }
    private val admobRewarded = BuildConfig.ADMOB_REWARDED_ID.takeIf { it.isNotBlank() }
        ?.let { AdMobRewardedAds(app, it) }

    val interstitialAds: InterstitialAds = admobInterstitial ?: NoInterstitialAds()

    /** Sem bloco de premiado configurado, as ajudas são entregues sem anúncio. */
    val rewardedAds: RewardedAds = admobRewarded ?: InstantRewardedAds()

    /** Compra única "remover anúncios" (Google Play Billing). */
    val removeAds: RemoveAdsBilling = PlayRemoveAdsBilling(app, progress, analytics).also { it.start() }

    /** Progresso na nuvem (Play Games). Desligado enquanto o ID do projeto não estiver em app/build.gradle.kts. */
    val cloud: CloudSave =
        if (BuildConfig.PLAY_GAMES_ENABLED) PlayGamesCloud(app) else NoCloudSave()

    /** Chamado quando o consentimento permite anúncios e o SDK terminou de iniciar. */
    fun onAdsReady() {
        if (!progress.adsRemoved) admobInterstitial?.preload()
        admobRewarded?.preload()
    }
}

class PopTubesApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        val analytics = FirebaseObservability.install(this)
        container = AppContainer(this, analytics)
    }
}
