package com.games.poppuzzle.ui

import com.games.poppuzzle.billing.RemoveAdsState
import com.games.poppuzzle.cloud.CloudState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.games.poppuzzle.core.Board
import com.games.poppuzzle.core.Level
import com.games.poppuzzle.core.LevelGenerator
import com.games.poppuzzle.data.LevelSource
import com.games.poppuzzle.data.ProgressStore
import com.games.poppuzzle.ui.game.GameController
import com.games.poppuzzle.ui.game.BoardCanvas
import com.games.poppuzzle.ui.game.GameScreen
import com.games.poppuzzle.ui.game.GameUiState
import com.games.poppuzzle.ui.home.HomeScreen
import com.games.poppuzzle.ui.theme.BackgroundBrush
import com.games.poppuzzle.ui.theme.PopTubesTheme

// Previews para o painel "Split" / "Design" do Android Studio.
// Só existem no editor: nada aqui roda no app.

private const val NIGHT = 0xFF120A2E

@Composable
private fun PreviewFrame(content: @Composable () -> Unit) {
    PopTubesTheme {
        Box(Modifier.fillMaxSize().background(BackgroundBrush)) { content() }
    }
}

/** Fase 7 de verdade (4 cores, 6 tubos). */
private val sampleLevel = LevelGenerator.generate(7)

private fun sampleState(
    board: Board = sampleLevel.board,
    isChallenge: Boolean = false,
    selected: Int? = null,
    isWon: Boolean = false,
    isStuck: Boolean = false,
    colorBlind: Boolean = false,
) = GameUiState(
    levelNumber = 7,
    board = board,
    par = sampleLevel.par,
    isChallenge = isChallenge,
    moves = if (isWon) sampleLevel.par else 3,
    selected = selected,
    undosLeft = 2,
    canUndo = true,
    hasHistory = true,
    extraTubeAvailable = !isWon,
    isWon = isWon,
    isStuck = isStuck,
    stars = if (isWon) 3 else 0,
    colorBlind = colorBlind,
)

@Preview(name = "Início", showBackground = true, backgroundColor = NIGHT, widthDp = 360, heightDp = 720)
@Composable
private fun HomePreview() = PreviewFrame {
    HomeScreen(
        level = 7,
        colorBlind = false,
        haptics = true,
        music = true,
        onPlay = {},
        onColorBlindChange = {},
        onHapticsChange = {},
        onMusicChange = {},
        removeAds = RemoveAdsState.ForSale("R$ 9,90"),
        cloud = CloudState.SignedOut,
    )
}

@Preview(name = "Início · produto ainda não cadastrado", showBackground = true, backgroundColor = NIGHT, widthDp = 360, heightDp = 720)
@Composable
private fun HomeNoProductPreview() = PreviewFrame {
    HomeScreen(
        level = 37,
        colorBlind = false,
        haptics = true,
        music = true,
        onPlay = {},
        onColorBlindChange = {},
        onHapticsChange = {},
        onMusicChange = {},
        cloud = CloudState.Synced,
        dailyStreak = 3,
        onAchievements = {},
    )
}

@Preview(name = "Início · sem anúncios e salvo na nuvem", showBackground = true, backgroundColor = NIGHT, widthDp = 360, heightDp = 720)
@Composable
private fun HomeOwnedPreview() = PreviewFrame {
    HomeScreen(
        level = 128,
        colorBlind = false,
        haptics = true,
        music = true,
        onPlay = {},
        onColorBlindChange = {},
        onHapticsChange = {},
        onMusicChange = {},
        removeAds = RemoveAdsState.Owned,
        cloud = CloudState.Synced,
        dailyStreak = 5,
        onAchievements = {},
    )
}

@Preview(name = "Jogo", showBackground = true, backgroundColor = NIGHT, widthDp = 360, heightDp = 720)
@Composable
private fun GamePreview() = PreviewFrame {
    GameScreen(
        state = sampleState(),
        onTubeTapped = {},
        onBack = {},
        onUndo = {},
        onRestart = {},
        onNextLevel = {},
        onReward = {},
    )
}

@Preview(name = "Jogo - bola selecionada", showBackground = true, backgroundColor = NIGHT, widthDp = 360, heightDp = 720)
@Composable
private fun GameSelectedPreview() = PreviewFrame {
    GameScreen(
        state = sampleState(selected = 0),
        onTubeTapped = {},
        onBack = {},
        onUndo = {},
        onRestart = {},
        onNextLevel = {},
        onReward = {},
    )
}

@Preview(name = "Jogo - modo daltônico", showBackground = true, backgroundColor = NIGHT, widthDp = 360, heightDp = 720)
@Composable
private fun GameColorBlindPreview() = PreviewFrame {
    GameScreen(
        state = sampleState(colorBlind = true),
        onTubeTapped = {},
        onBack = {},
        onUndo = {},
        onRestart = {},
        onNextLevel = {},
        onReward = {},
    )
}

@Preview(name = "Fase Desafio", showBackground = true, backgroundColor = NIGHT, widthDp = 360, heightDp = 720)
@Composable
private fun ChallengePreview() = PreviewFrame {
    val level = LevelGenerator.generate(57)
    GameScreen(
        state = sampleState(board = level.board, isChallenge = true),
        onTubeTapped = {},
        onBack = {},
        onUndo = {},
        onRestart = {},
        onNextLevel = {},
        onReward = {},
    )
}

@Preview(name = "Vitória", showBackground = true, backgroundColor = NIGHT, widthDp = 360, heightDp = 720)
@Composable
private fun WinPreview() = PreviewFrame {
    val solved = Board.of(
        listOf(0, 0, 0, 0), listOf(1, 1, 1, 1), listOf(2, 2, 2, 2), listOf(3, 3, 3, 3), emptyList(), emptyList(),
    )
    GameScreen(
        state = sampleState(board = solved, isWon = true),
        onTubeTapped = {},
        onBack = {},
        onUndo = {},
        onRestart = {},
        onNextLevel = {},
        onReward = {},
    )
}

@Preview(name = "Tabuleiro grande (11 cores, 2 linhas)", showBackground = true, backgroundColor = NIGHT, widthDp = 360, heightDp = 520)
@Composable
private fun BigBoardPreview() = PreviewFrame {
    BoardCanvas(
        board = LevelGenerator.generate(1301).board,
        selected = null,
        lastMove = null,
        invalidTap = null,
        completedTube = null,
        colorBlind = false,
        onTubeTapped = {},
        modifier = Modifier.fillMaxSize(),
    )
}

@Preview(name = "Tablet", showBackground = true, backgroundColor = NIGHT, widthDp = 800, heightDp = 1280)
@Composable
private fun TabletPreview() = PreviewFrame {
    GameScreen(
        state = sampleState(),
        onTubeTapped = {},
        onBack = {},
        onUndo = {},
        onRestart = {},
        onNextLevel = {},
        onReward = {},
    )
}

/** Fases geradas na hora e progresso só em memória, para jogar dentro do preview. */
private class PreviewLevels : LevelSource {
    override fun level(number: Int): Level = LevelGenerator.generate(number)
}

private class PreviewProgress : ProgressStore {
    override var currentLevel: Int = 1
    override var colorBlind: Boolean = false
    override var haptics: Boolean = false
    override var music: Boolean = false
    override var adsRemoved: Boolean = false
}

/**
 * Jogável: no painel de preview, clique no ícone "Start Interactive Mode"
 * e jogue com o mouse (desfazer, reiniciar, +1 tubo e próxima fase funcionam).
 */
@Preview(name = "Jogável (modo interativo)", showBackground = true, backgroundColor = NIGHT, widthDp = 360, heightDp = 720)
@Composable
private fun PlayablePreview() = PreviewFrame {
    val controller = remember { GameController(PreviewLevels(), PreviewProgress()) }
    val state by controller.state.collectAsState()
    GameScreen(
        state = state,
        onTubeTapped = controller::onTubeTapped,
        onBack = {},
        onUndo = controller::undo,
        onRestart = controller::restart,
        onNextLevel = controller::nextLevel,
        onReward = controller::grantReward,
    )
}
