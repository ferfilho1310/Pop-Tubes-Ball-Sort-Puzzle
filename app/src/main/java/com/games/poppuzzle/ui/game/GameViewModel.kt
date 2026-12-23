package com.games.poppuzzle.ui.game

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.games.poppuzzle.PopTubesApp
import com.games.poppuzzle.ads.InterstitialPolicy
import com.games.poppuzzle.ads.RewardType
import com.games.poppuzzle.analytics.AnalyticsLogger
import com.games.poppuzzle.cloud.SaveData
import com.games.poppuzzle.data.LevelSource
import com.games.poppuzzle.data.PlayerStats
import com.games.poppuzzle.data.ProgressStore
import kotlinx.coroutines.flow.StateFlow

/** Mantém a partida viva em rotações de tela e repassa tudo ao [GameController]. */
class GameViewModel(
    levels: LevelSource,
    progress: ProgressStore,
    analytics: AnalyticsLogger,
    stats: PlayerStats,
) : ViewModel() {

    private val controller = GameController(levels, progress, InterstitialPolicy(), analytics, stats)

    val state: StateFlow<GameUiState> = controller.state
    val savedLevel: Int get() = controller.savedLevel

    fun play() = controller.play()
    fun onTubeTapped(index: Int) = controller.onTubeTapped(index)
    fun undo() = controller.undo()
    fun restart() = controller.restart()
    fun nextLevel() = controller.nextLevel()
    fun shouldShowInterstitial() = controller.shouldShowInterstitial()
    fun onInterstitialShown() = controller.onInterstitialShown()
    fun grantReward(type: RewardType) = controller.grantReward(type)
    fun setColorBlind(enabled: Boolean) = controller.setColorBlind(enabled)
    fun setHaptics(enabled: Boolean) = controller.setHaptics(enabled)
    fun setMusic(enabled: Boolean) = controller.setMusic(enabled)
    fun currentSave() = controller.currentSave()
    fun applyCloudSave(cloud: SaveData?) = controller.applyCloudSave(cloud)
    fun startDaily(today: Long) = controller.startDaily(today)
    fun isDailyDoneToday(today: Long) = controller.isDailyDoneToday(today)
    fun dailyStreak(today: Long) = controller.dailyStreak(today)
    fun achievementsReached() = controller.achievementsReached()

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as PopTubesApp
                GameViewModel(app.container.levels, app.container.progress, app.container.analytics, app.container.stats)
            }
        }
    }
}
