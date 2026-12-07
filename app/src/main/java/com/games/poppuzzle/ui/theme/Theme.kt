package com.games.poppuzzle.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/** Cores das bolas, na ordem dos ids de cor do core (0..11). */
val BallColors = listOf(
    Color(0xFFE53935), // vermelho
    Color(0xFF1E88E5), // azul
    Color(0xFF43A047), // verde
    Color(0xFFFDD835), // amarelo
    Color(0xFF8E24AA), // roxo
    Color(0xFFFB8C00), // laranja
    Color(0xFF26C6DA), // ciano
    Color(0xFFF06292), // rosa
    Color(0xFFAEEA00), // lima
    Color(0xFF8D6E63), // marrom
    Color(0xFFECEFF1), // branco
    Color(0xFF3949AB), // anil
)

/** Símbolos do modo daltônico, um por cor. */
val BallSymbols = listOf("●", "▲", "■", "◆", "★", "✚", "♥", "♠", "♣", "✿", "✦", "✕")

val Pop = Color(0xFFFF4FA3)
val PopDeep = Color(0xFF2A1458)
val Night = Color(0xFF120A2E)

val BackgroundBrush = Brush.verticalGradient(listOf(PopDeep, Night))

private val PopTubesColors = darkColorScheme(
    primary = Pop,
    onPrimary = Color.White,
    secondary = Color(0xFF26C6DA),
    onSecondary = Color(0xFF00242A),
    background = Night,
    onBackground = Color.White,
    surface = Color(0xFF231447),
    onSurface = Color.White,
    surfaceVariant = Color(0xFF34205F),
    onSurfaceVariant = Color(0xFFD9CCF5),
)

@Composable
fun PopTubesTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = PopTubesColors, content = content)
}
