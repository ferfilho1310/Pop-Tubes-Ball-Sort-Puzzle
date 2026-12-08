package com.games.poppuzzle

import android.app.Application
import com.games.poppuzzle.ads.InstantRewardedAds
import com.games.poppuzzle.ads.InterstitialAds
import com.games.poppuzzle.ads.RewardedAds
import com.games.poppuzzle.ads.TestInterstitialAds
import com.games.poppuzzle.audio.MusicPlayer
import com.games.poppuzzle.data.AssetLevelSource
import com.games.poppuzzle.data.LevelSource
import com.games.poppuzzle.data.ProgressStore
import com.games.poppuzzle.data.SharedPrefsProgressStore

/** Dependências do app, criadas uma vez. Substitui um framework de DI enquanto o app é pequeno. */
class AppContainer(app: Application) {
    val levels: LevelSource = AssetLevelSource(app)
    val progress: ProgressStore = SharedPrefsProgressStore(app)
    val music: MusicPlayer = MusicPlayer(app)

    /** Troque por AdMobRewardedAds quando o AdMob entrar (Fase 4 do tasks.md). */
    val rewardedAds: RewardedAds = InstantRewardedAds()

    /** Troque por AdMobInterstitialAds na Fase 4. */
    val interstitialAds: InterstitialAds = TestInterstitialAds()
}

class PopTubesApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
