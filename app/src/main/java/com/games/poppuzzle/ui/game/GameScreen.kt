package com.games.poppuzzle.ui.game

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.games.poppuzzle.R
import com.games.poppuzzle.ads.RewardType
import com.games.poppuzzle.ui.theme.Pop

@Composable
fun GameScreen(
    state: GameUiState,
    onTubeTapped: (Int) -> Unit,
    onBack: () -> Unit,
    onUndo: () -> Unit,
    onRestart: () -> Unit,
    onNextLevel: () -> Unit,
    onReward: (RewardType) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(state.lastMove?.id) {
        if (state.haptics && state.lastMove != null) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }
    LaunchedEffect(state.invalidTap?.id) {
        if (state.haptics && state.invalidTap != null) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    Box(modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onBack) { Text("←", fontSize = 26.sp) }
                Text(
                    text = if (state.isDaily) stringResource(R.string.daily_title)
                    else stringResource(R.string.level_title, state.levelNumber),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onRestart) { Text("↻", fontSize = 26.sp) }
            }
            if (state.isChallenge) {
                Text(
                    text = stringResource(R.string.challenge_badge),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFFB74D),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Text(
                text = stringResource(R.string.moves_and_par, state.moves, state.par),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )

            BoardCanvas(
                board = state.board,
                selected = state.selected,
                lastMove = state.lastMove,
                invalidTap = state.invalidTap,
                completedTube = state.completedTube,
                colorBlind = state.colorBlind,
                onTubeTapped = onTubeTapped,
                modifier = Modifier.weight(1f).fillMaxWidth().padding(vertical = 8.dp),
            )

            Row(
                Modifier.fillMaxWidth().padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            ) {
                if (state.undosLeft > 0 || !state.hasHistory) {
                    FilledTonalButton(onClick = onUndo, enabled = state.canUndo) {
                        Text(stringResource(R.string.undo_count, state.undosLeft))
                    }
                } else {
                    FilledTonalButton(onClick = { onReward(RewardType.MORE_UNDOS) }) {
                        Text(stringResource(R.string.reward_more_undos))
                    }
                }
                FilledTonalButton(
                    onClick = { onReward(RewardType.EXTRA_TUBE) },
                    enabled = state.extraTubeAvailable,
                ) {
                    Text(stringResource(R.string.reward_extra_tube))
                }
                if (state.canSkip) {
                    FilledTonalButton(onClick = { onReward(RewardType.SKIP_LEVEL) }) {
                        Text(stringResource(R.string.reward_skip))
                    }
                }
            }
        }

        if (state.isWon) {
            WinOverlay(
                stars = state.stars,
                moves = state.moves,
                onNext = onNextLevel,
                dailyStreak = state.dailyStreak.takeIf { state.isDaily },
            )
        }

        if (state.isStuck) {
            AlertDialog(
                onDismissRequest = {},
                title = { Text(stringResource(R.string.stuck_title)) },
                text = { Text(stringResource(R.string.stuck_message)) },
                confirmButton = {
                    if (state.extraTubeAvailable) {
                        TextButton(onClick = { onReward(RewardType.EXTRA_TUBE) }) {
                            Text(stringResource(R.string.reward_extra_tube))
                        }
                    }
                },
                dismissButton = {
                    Row {
                        if (state.canUndo) {
                            TextButton(onClick = onUndo) { Text(stringResource(R.string.undo)) }
                        }
                        TextButton(onClick = onRestart) { Text(stringResource(R.string.restart)) }
                    }
                },
            )
        }
    }
}

@Composable
private fun WinOverlay(stars: Int, moves: Int, onNext: () -> Unit, dailyStreak: Int? = null) {
    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier.padding(32.dp).widthIn(max = 360.dp),
        ) {
            Column(
                Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    stringResource(R.string.win_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "★".repeat(stars) + "☆".repeat(3 - stars),
                    fontSize = 40.sp,
                    color = Color(0xFFFFD54F),
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.win_moves, moves),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (dailyStreak != null && dailyStreak > 0) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        stringResource(R.string.daily_win_streak, dailyStreak),
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFFB74D),
                    )
                }
                Spacer(Modifier.height(20.dp))
                Button(
                    onClick = onNext,
                    colors = ButtonDefaults.buttonColors(containerColor = Pop),
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) {
                    Text(
                        stringResource(if (dailyStreak != null) R.string.daily_back_home else R.string.next_level),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}
