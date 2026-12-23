package com.games.poppuzzle

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.games.poppuzzle.ads.RewardType
import com.games.poppuzzle.billing.RemoveAdsState
import com.games.poppuzzle.cloud.CloudState
import com.games.poppuzzle.daily.DayClock
import com.games.poppuzzle.data.PlayerStats
import com.games.poppuzzle.reminders.Reminders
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
        if (savedInstanceState == null && intent.getBooleanExtra(Reminders.EXTRA_FROM_NOTIFICATION, false)) {
            container.analytics.log("notification_open")
        }
        setContent {
            PopTubesTheme {
                PopTubesRoot(
                    onRewardRequest = { type, grant -> rewardedAds.show(this@MainActivity, type) { grant() } },
                    onMusicChange = container.music::setEnabled,
                    onInterstitialRequest = { done -> container.interstitialAds.show(this@MainActivity, done) },
                    privacyOptionsRequired = container.adsConsent.privacyOptionsRequired,
                    onPrivacyOptions = { container.adsConsent.showPrivacyOptions(this@MainActivity) },
                    removeAds = container.removeAds.state,
                    onRemoveAds = { container.removeAds.purchase(this@MainActivity) },
                    cloud = container.cloud.state,
                    onCloudSync = { vm, manual ->
                        if (manual) container.cloud.signIn(this@MainActivity, vm::currentSave, vm::applyCloudSave)
                        else container.cloud.sync(this@MainActivity, vm::currentSave, vm::applyCloudSave)
                    },
                    onCloudSave = { vm -> container.cloud.save(this@MainActivity, vm.currentSave()) },
                    onUnlockAchievements = { vm -> container.cloud.unlock(this@MainActivity, vm.achievementsReached()) },
                    onShowAchievements = { container.cloud.showAchievements(this@MainActivity) }
                        .takeIf { container.cloud.hasAchievements },
                    stats = container.stats,
                )
            }
        }
    }

    // Música só com o jogo na tela.
    override fun onStart() {
        super.onStart()
        (application as PopTubesApp).container.music.onAppVisible()
        Reminders.cancel(this) // está jogando: sem lembrete
    }

    // Compras feitas fora do app (ou reembolsos) aparecem ao voltar para o jogo.
    override fun onResume() {
        super.onResume()
        (application as PopTubesApp).container.removeAds.refresh()
    }

    override fun onStop() {
        (application as PopTubesApp).container.music.onAppHidden()
        Reminders.schedule(this) // 1, 3 e 7 dias depois, entre 9h e 21h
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
    removeAds: StateFlow<RemoveAdsState>,
    onRemoveAds: () -> Unit,
    cloud: StateFlow<CloudState>,
    /** manual = botão "Entrar no Play Games"; senão login silencioso ao abrir. */
    onCloudSync: (GameViewModel, manual: Boolean) -> Unit,
    onCloudSave: (GameViewModel) -> Unit,
    onUnlockAchievements: (GameViewModel) -> Unit,
    onShowAchievements: (() -> Unit)?,
    stats: PlayerStats,
) {
    val vm: GameViewModel = viewModel(factory = GameViewModel.Factory)
    val state by vm.state.collectAsState()
    val removeAdsState by removeAds.collectAsState()
    val cloudState by cloud.collectAsState()
    // Ao abrir: login silencioso do Play Games e restauração do progresso.
    LaunchedEffect(Unit) { onCloudSync(vm, false) }
    // A cada fase vencida: grava na nuvem e desbloqueia conquistas novas.
    LaunchedEffect(state.isWon, state.levelNumber, state.dailyDay) {
        if (state.isWon) {
            onCloudSave(vm)
            onUnlockAchievements(vm)
        }
    }
    // Ao conectar no Play Games, desbloqueia o que já foi alcançado antes (inclusive vindo da nuvem).
    LaunchedEffect(cloudState) { if (cloudState == CloudState.Synced) onUnlockAchievements(vm) }

    val today = remember { DayClock.today() }

    val showPrivacyOptions by privacyOptionsRequired.collectAsState()
    var inGame by rememberSaveable { mutableStateOf(false) }

    // Permissão de notificação (Android 13+): pedida uma vez, na tela inicial, depois de 3 fases vencidas.
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(vm.savedLevel, inGame) {
        if (Build.VERSION.SDK_INT >= 33 && !inGame && vm.savedLevel >= 4 && !stats.notificationPermissionAsked) {
            stats.notificationPermissionAsked = true
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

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
                    if (state.isDaily) {
                        inGame = false // desafio diário vencido: volta ao início
                    } else if (vm.shouldShowInterstitial()) {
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
                removeAds = removeAdsState,
                onRemoveAds = onRemoveAds,
                cloud = cloudState,
                onCloudSignIn = { onCloudSync(vm, true) },
                dailyDone = vm.isDailyDoneToday(today),
                dailyStreak = vm.dailyStreak(today),
                onDaily = {
                    vm.startDaily(today)
                    inGame = true
                },
                onAchievements = onShowAchievements.takeIf { cloudState == CloudState.Synced },
            )
        }
    }
}
