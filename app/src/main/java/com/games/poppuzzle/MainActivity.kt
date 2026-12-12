package com.games.poppuzzle

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.games.poppuzzle.ads.RewardType
import com.games.poppuzzle.observability.FirebaseObservability
import com.games.poppuzzle.ui.game.GameScreen
import com.games.poppuzzle.ui.game.GameViewModel
import com.games.poppuzzle.ui.home.HomeScreen
import com.games.poppuzzle.ui.theme.BackgroundBrush
import com.games.poppuzzle.ui.theme.PopTubesTheme
import kotlinx.coroutines.flow.StateFlow

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        FirebaseObservability.maybeTestCrash(this)
        enableEdgeToEdge()
        val container = (application as PopTubesApp).container
        val rewardedAds = container.rewardedAds
        container.music.setEnabled(container.progress.music)
        container.adsConsent.gather(this) { container.onAdsReady() }
        setContent {
            PopTubesTheme {
                PopTubesRoot(
                    onRewardRequest = { type, grant -> rewardedAds.show(this@MainActivity, type) { grant() } },
                    onMusicChange = container.music::setEnabled,
                    onInterstitialRequest = { done -> container.interstitialAds.show(this@MainActivity, done) },
                    privacyOptionsRequired = container.adsConsent.privacyOptionsRequired,
                    onPrivacyOptions = { container.adsConsent.showPrivacyOptions(this@MainActivity) },
                )
            }
        }
    }

    // Música só com o jogo na tela.
    override fun onStart() {
        super.onStart()
        (application as PopTubesApp).container.music.onAppVisible()
    }

    override fun onStop() {
        (application as PopTubesApp).container.music.onAppHidden()
        super.onStop()
    }
}

@Composable
private fun PopTubesRoot(
    onRewardRequest: (RewardType, () -> Unit) -> Unit,
    onMusicChange: (Boolean) -> Unit,
    onInterstitialRequest: (onFinished: () -> Unit) -> Unit,
    privacyOptionsRequired: StateFlow<Boolean>,
    onPrivacyOptions: () -> Unit,
) {
    val vm: GameViewModel = viewModel(factory = GameViewModel.Factory)
    val state by vm.state.collectAsState()
    val showPrivacyOptions by privacyOptionsRequired.collectAsState()
    var inGame by rememberSaveable { mutableStateOf(false) }

    Box(
        Modifier
            .fillMaxSize()
            .background(BackgroundBrush)
            .safeDrawingPadding()
    ) {
        if (inGame) {
            BackHandler { inGame = false }
            GameScreen(
                state = state,
                onTubeTapped = vm::onTubeTapped,
                onBack = { inGame = false },
                onUndo = vm::undo,
                onRestart = vm::restart,
                onNextLevel = {
                    if (vm.shouldShowInterstitial()) {
                        onInterstitialRequest {
                            vm.onInterstitialShown()
                            vm.nextLevel()
                        }
                    } else {
                        vm.nextLevel()
                    }
                },
                onReward = { type -> onRewardRequest(type) { vm.grantReward(type) } },
            )
        } else {
            HomeScreen(
                level = vm.savedLevel,
                colorBlind = state.colorBlind,
                haptics = state.haptics,
                music = state.music,
                onPlay = {
                    vm.play()
                    inGame = true
                },
                onColorBlindChange = vm::setColorBlind,
                onHapticsChange = vm::setHaptics,
                onMusicChange = { enabled ->
                    vm.setMusic(enabled)
                    onMusicChange(enabled)
                },
                onPrivacyOptions = onPrivacyOptions.takeIf { showPrivacyOptions },
            )
        }
    }
}
