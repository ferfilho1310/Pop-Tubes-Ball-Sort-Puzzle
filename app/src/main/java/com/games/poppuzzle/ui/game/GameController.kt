package com.games.poppuzzle.ui.game

import com.games.poppuzzle.ads.InterstitialPolicy
import com.games.poppuzzle.ads.RewardType
import com.games.poppuzzle.analytics.AnalyticsLogger
import com.games.poppuzzle.analytics.GameEvents
import com.games.poppuzzle.analytics.NoAnalytics
import com.games.poppuzzle.achievements.Achievement
import com.games.poppuzzle.cloud.SaveData
import com.games.poppuzzle.daily.DailyChallenge
import com.games.poppuzzle.data.InMemoryStats
import com.games.poppuzzle.data.PlayerStats
import com.games.poppuzzle.core.Board
import com.games.poppuzzle.core.GameSession
import com.games.poppuzzle.core.REWARDED_UNDOS
import com.games.poppuzzle.core.isChallenge
import com.games.poppuzzle.data.LevelSource
import com.games.poppuzzle.data.ProgressStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Uma bola que acabou de se mover (a tela anima o voo). */
data class MoveEvent(val id: Long, val from: Int, val to: Int, val color: Int)

/** Algo que aconteceu num tubo: toque inválido (treme) ou tubo completo (brilha). */
data class TubeEvent(val id: Long, val tube: Int)

data class GameUiState(
    val levelNumber: Int,
    val board: Board,
    val par: Int,
    /** Fase "Desafio": começa com só um tubo vazio. */
    val isChallenge: Boolean = false,
    val moves: Int = 0,
    val selected: Int? = null,
    val undosLeft: Int = 0,
    val canUndo: Boolean = false,
    val hasHistory: Boolean = false,
    val extraTubeAvailable: Boolean = true,
    val canSkip: Boolean = false,
    val isWon: Boolean = false,
    val isStuck: Boolean = false,
    val stars: Int = 0,
    val lastMove: MoveEvent? = null,
    val invalidTap: TubeEvent? = null,
    val completedTube: TubeEvent? = null,
    val colorBlind: Boolean = false,
    val haptics: Boolean = true,
    val music: Boolean = true,
    /** Dia do desafio diário em jogo; null = fase normal. */
    val dailyDay: Long? = null,
    /** Sequência do desafio diário depois de vencê-lo (para a tela de vitória). */
    val dailyStreak: Int = 0,
) {
    val isDaily: Boolean get() = dailyDay != null
}

/**
 * Toda a lógica da tela de jogo, sem dependência de Android, para ser testada com JUnit.
 * O [GameViewModel] só repassa as chamadas.
 */
class GameController(
    private val levels: LevelSource,
    private val progress: ProgressStore,
    private val interstitials: InterstitialPolicy = InterstitialPolicy(),
    analytics: AnalyticsLogger = NoAnalytics,
    private val stats: PlayerStats = InMemoryStats(),
) {
    private val events = GameEvents(analytics)
    private var startLogged = -1
    private var session: GameSession
    private var eventId = 0L

    private val _state: MutableStateFlow<GameUiState>
    val state: StateFlow<GameUiState>

    init {
        val level = levels.level(progress.currentLevel)
        session = GameSession(level.board)
        _state = MutableStateFlow(
            GameUiState(
                levelNumber = level.number,
                board = level.board,
                par = level.par,
                isChallenge = level.isChallenge,
                colorBlind = progress.colorBlind,
                haptics = progress.haptics,
                music = progress.music,
            ).withSession(session)
        )
        state = _state.asStateFlow()
    }

    /** Fase salva no progresso (a próxima a jogar). */
    val savedLevel: Int get() = progress.currentLevel

    /** Botão Jogar: continua a fase em andamento ou abre a fase salva. */
    fun play() {
        val current = _state.value
        if (!current.isDaily && current.levelNumber == progress.currentLevel && !current.isWon) {
            logStartOnce(current.levelNumber, current.isChallenge)
            return
        }
        startLevel()
    }

    fun startLevel(number: Int = progress.currentLevel) {
        loadLevel(number)
        logStartOnce(number, _state.value.isChallenge)
    }

    /** Abre o desafio diário de [today] (ver [DailyChallenge]). Não mexe na fase salva. */
    fun startDaily(today: Long) {
        loadLevel(DailyChallenge.levelFor(today), dailyDay = today)
        events.dailyStart(today, DailyChallenge.currentStreak(stats, today))
    }

    fun isDailyDoneToday(today: Long) = DailyChallenge.isDoneToday(stats, today)
    fun dailyStreak(today: Long) = DailyChallenge.currentStreak(stats, today)

    /** Conquistas já alcançadas (o Play Games ignora as que já estavam desbloqueadas). */
    fun achievementsReached(): Set<Achievement> = Achievement.reached(progress.currentLevel - 1, stats)

    /** Monta o tabuleiro da fase sem registrar "level_start" (usado ao restaurar da nuvem). */
    private fun loadLevel(number: Int, dailyDay: Long? = null) {
        val level = levels.level(number)
        session = GameSession(level.board)
        _state.value = _state.value.copy(
            levelNumber = level.number,
            par = level.par,
            isChallenge = level.isChallenge,
            selected = null,
            isWon = false,
            stars = 0,
            lastMove = null,
            invalidTap = null,
            completedTube = null,
            dailyDay = dailyDay,
            dailyStreak = 0,
        ).withSession(session)
        startLogged = -1
    }

    private fun logStartOnce(level: Int, challenge: Boolean) {
        if (startLogged == level) return
        startLogged = level
        events.levelStart(level, challenge)
    }

    fun onTubeTapped(index: Int) {
        val current = _state.value
        if (current.isWon || index !in session.board.tubes.indices) return
        val selected = current.selected
        val tube = session.board.tubes[index]

        when {
            selected == null -> {
                if (tube.isEmpty || tube.isComplete) {
                    _state.value = current.copy(invalidTap = TubeEvent(++eventId, index))
                } else {
                    _state.value = current.copy(selected = index)
                }
            }

            selected == index -> _state.value = current.copy(selected = null)

            else -> {
                val color = session.board.tubes[selected].top
                if (color != null && session.move(selected, index)) {
                    val destination = session.board.tubes[index]
                    val won = session.isWon
                    var dailyStreak = 0
                    val stars = starsFor(session.moveCount, current.par)
                    if (won) {
                        if (stars == 3) stats.threeStarWins += 1
                    }
                    if (won && current.dailyDay != null) {
                        dailyStreak = DailyChallenge.complete(stats, current.dailyDay)
                        events.dailyComplete(current.dailyDay, session.moveCount, stars, dailyStreak)
                    } else if (won) {
                        if (current.isChallenge) stats.challengeWins += 1
                        val firstClear = current.levelNumber >= progress.currentLevel
                        progress.currentLevel = maxOf(progress.currentLevel, current.levelNumber + 1)
                        interstitials.onLevelCompleted()
                        events.levelComplete(
                            level = current.levelNumber, moves = session.moveCount, par = current.par,
                            stars = starsFor(session.moveCount, current.par), challenge = current.isChallenge,
                            firstClear = firstClear,
                        )
                    }
                    _state.value = current.copy(
                        selected = null,
                        lastMove = MoveEvent(++eventId, selected, index, color),
                        completedTube = if (destination.isComplete) TubeEvent(++eventId, index) else current.completedTube,
                        isWon = won,
                        stars = if (won) stars else 0,
                        dailyStreak = dailyStreak,
                    ).withSession(session)
                } else {
                    _state.value = current.copy(invalidTap = TubeEvent(++eventId, index))
                }
            }
        }
    }

    fun undo() {
        if (session.undo()) {
            _state.value = _state.value.copy(selected = null, lastMove = null).withSession(session)
        }
    }

    fun restart() {
        events.levelRestart(_state.value.levelNumber, session.moveCount)
        session.restart()
        _state.value = _state.value.copy(selected = null, lastMove = null, isWon = false).withSession(session)
    }

    /** Chamado depois que o anúncio premiado confirmou a recompensa. */
    fun grantReward(type: RewardType) {
        interstitials.onRewardedWatched()
        events.rewardEarned(type, _state.value.levelNumber)
        when (type) {
            RewardType.MORE_UNDOS -> session.addUndos(REWARDED_UNDOS)
            RewardType.EXTRA_TUBE -> session.addExtraTube()
            RewardType.SKIP_LEVEL -> {
                val next = _state.value.levelNumber + 1
                progress.currentLevel = maxOf(progress.currentLevel, next)
                startLevel(next)
                return
            }
        }
        _state.value = _state.value.copy(selected = null, lastMove = null).withSession(session)
    }

    fun nextLevel() = startLevel(_state.value.levelNumber + 1)

    /** Ao tocar em "Próxima fase": mostrar o intersticial antes? (regra em [InterstitialPolicy]) */
    fun shouldShowInterstitial(): Boolean {
        val current = _state.value
        return current.isWon && !current.isDaily && !progress.adsRemoved && interstitials.shouldShow(current.levelNumber)
    }

    /** O que vai para a nuvem do Play Games. */
    fun currentSave() = SaveData(
        level = progress.currentLevel,
        colorBlind = progress.colorBlind,
        haptics = progress.haptics,
        music = progress.music,
        challengeWins = stats.challengeWins,
        threeStarWins = stats.threeStarWins,
        dailyLastDay = stats.dailyLastDay,
        dailyStreak = stats.dailyStreak,
        dailyBestStreak = stats.dailyBestStreak,
        dailyCompletions = stats.dailyCompletions,
    )

    /**
     * Aplica o salvamento da nuvem se ele estiver mais à frente ([SaveData.merge]).
     * Se a tela estiver numa fase anterior, ela passa para a fase restaurada.
     * Devolve o salvamento resultante (para regravar na nuvem quando o aparelho estiver à frente).
     */
    fun applyCloudSave(cloud: SaveData?): SaveData {
        val local = currentSave()
        val merged = SaveData.merge(local, cloud)
        if (merged == local) return local
        progress.currentLevel = merged.level
        progress.colorBlind = merged.colorBlind
        progress.haptics = merged.haptics
        progress.music = merged.music
        stats.challengeWins = merged.challengeWins
        stats.threeStarWins = merged.threeStarWins
        stats.dailyLastDay = merged.dailyLastDay
        stats.dailyStreak = merged.dailyStreak
        stats.dailyBestStreak = merged.dailyBestStreak
        stats.dailyCompletions = merged.dailyCompletions
        _state.value = _state.value.copy(colorBlind = merged.colorBlind, haptics = merged.haptics, music = merged.music)
        if (!_state.value.isDaily && _state.value.levelNumber < merged.level) loadLevel(merged.level)
        return merged
    }

    fun onInterstitialShown() = interstitials.onInterstitialShown()

    fun setColorBlind(enabled: Boolean) {
        progress.colorBlind = enabled
        events.setting("color_blind", enabled)
        _state.value = _state.value.copy(colorBlind = enabled)
    }

    fun setHaptics(enabled: Boolean) {
        progress.haptics = enabled
        events.setting("haptics", enabled)
        _state.value = _state.value.copy(haptics = enabled)
    }

    fun setMusic(enabled: Boolean) {
        progress.music = enabled
        events.setting("music", enabled)
        _state.value = _state.value.copy(music = enabled)
    }

    private fun GameUiState.withSession(s: GameSession) = copy(
        board = s.board,
        moves = s.moveCount,
        undosLeft = s.undosLeft,
        canUndo = s.canUndo,
        hasHistory = s.hasHistory,
        extraTubeAvailable = !s.extraTubeUsed && !s.isWon,
        canSkip = s.canSkip && !s.isWon && dailyDay == null,
        isStuck = s.isStuck,
    )

    companion object {
        /** 3 estrelas até o par, 2 até 50% acima, 1 depois disso. */
        fun starsFor(moves: Int, par: Int): Int = when {
            moves <= par -> 3
            moves * 2 <= par * 3 -> 2
            else -> 1
        }
    }
}
