package com.games.poppuzzle.ui.game

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import com.games.poppuzzle.core.Board
import com.games.poppuzzle.ui.theme.BallColors
import com.games.poppuzzle.ui.theme.BallSymbols
import com.games.poppuzzle.ui.theme.Pop
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.min
import kotlin.math.sin

/**
 * Desenha o tabuleiro e transforma toques em índices de tubo.
 * Animações: bola selecionada sobe, bola voa em arco até o destino,
 * tubo treme no toque inválido e brilha quando fica completo.
 */
@Composable
fun BoardCanvas(
    board: Board,
    selected: Int?,
    lastMove: MoveEvent?,
    invalidTap: TubeEvent?,
    completedTube: TubeEvent?,
    colorBlind: Boolean,
    onTubeTapped: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val textMeasurer = rememberTextMeasurer()
    val currentBoard by rememberUpdatedState(board)
    val currentOnTap by rememberUpdatedState(onTubeTapped)

    val lift = remember { Animatable(0f) }
    val flight = remember { Animatable(1f) }
    val shake = remember { Animatable(1f) }
    val glow = remember { Animatable(1f) }

    LaunchedEffect(selected) {
        if (selected != null) {
            lift.snapTo(0f)
            lift.animateTo(1f, tween(140, easing = FastOutSlowInEasing))
        }
    }
    LaunchedEffect(lastMove?.id) {
        if (lastMove != null) {
            flight.snapTo(0f)
            flight.animateTo(1f, tween(260, easing = FastOutSlowInEasing))
        } else {
            flight.snapTo(1f)
        }
    }
    LaunchedEffect(invalidTap?.id) {
        if (invalidTap != null) {
            shake.snapTo(0f)
            shake.animateTo(1f, tween(320))
        }
    }
    LaunchedEffect(completedTube?.id) {
        if (completedTube != null) {
            glow.snapTo(0f)
            glow.animateTo(1f, tween(700))
        }
    }

    Canvas(
        modifier = modifier.pointerInput(Unit) {
            detectTapGestures { offset ->
                val b = currentBoard
                val layout = computeLayout(size.width.toFloat(), size.height.toFloat(), b.size, b.capacity())
                val index = layout.hitRects.indexOfFirst { it.contains(offset) }
                if (index >= 0) currentOnTap(index)
            }
        }
    ) {
        val layout = computeLayout(size.width, size.height, board.size, board.capacity())
        val ballDiameter = layout.ball
        val radius = ballDiameter * 0.46f
        val flying = lastMove != null && flight.value < 1f &&
            lastMove.to in board.tubes.indices && board.tubes[lastMove.to].balls.isNotEmpty()

        board.tubes.forEachIndexed { i, tube ->
            var rect = layout.tubeRects[i]
            if (invalidTap?.tube == i && shake.value < 1f) {
                val t = shake.value
                val dx = sin(t * PI.toFloat() * 6f) * ballDiameter * 0.18f * (1f - t)
                rect = rect.translate(Offset(dx, 0f))
            }

            if (completedTube?.tube == i && glow.value < 1f) {
                val pad = ballDiameter * 0.18f
                drawRoundRect(
                    color = Pop.copy(alpha = 0.55f * (1f - glow.value)),
                    topLeft = Offset(rect.left - pad, rect.top - pad),
                    size = Size(rect.width + pad * 2, rect.height + pad * 2),
                    cornerRadius = CornerRadius(rect.width),
                )
            }

            drawTube(rect, ballDiameter)

            val last = tube.balls.lastIndex
            tube.balls.forEachIndexed { k, color ->
                val hiddenBySelection = i == selected && k == last
                val hiddenByFlight = flying && i == lastMove?.to && k == last
                if (!hiddenBySelection && !hiddenByFlight) {
                    drawBall(slotCenter(rect, ballDiameter, k), radius, color, colorBlind, textMeasurer)
                }
            }

            if (i == selected && last >= 0) {
                val from = slotCenter(rect, ballDiameter, last)
                val to = liftCenter(rect, ballDiameter)
                drawBall(lerpOffset(from, to, lift.value), radius, tube.balls[last], colorBlind, textMeasurer)
            }
        }

        if (flying && lastMove != null) {
            val fromRect = layout.tubeRects[lastMove.from]
            val toRect = layout.tubeRects[lastMove.to]
            val start = liftCenter(fromRect, ballDiameter)
            val end = slotCenter(toRect, ballDiameter, board.tubes[lastMove.to].balls.lastIndex)
            val peak = min(start.y, liftCenter(toRect, ballDiameter).y) - ballDiameter * 0.8f
            val control = Offset((start.x + end.x) / 2f, peak)
            drawBall(quadratic(start, control, end, flight.value), radius, lastMove.color, colorBlind, textMeasurer)
        }
    }
}

private fun Board.capacity(): Int = tubes.firstOrNull()?.capacity ?: 4

private class BoardLayout(val tubeRects: List<Rect>, val hitRects: List<Rect>, val ball: Float)

/** Até 6 tubos numa linha; acima disso, duas linhas centralizadas. */
private fun computeLayout(width: Float, height: Float, tubeCount: Int, capacity: Int): BoardLayout {
    if (tubeCount == 0 || width <= 0f || height <= 0f) return BoardLayout(emptyList(), emptyList(), 0f)
    val rows = if (tubeCount <= 6) 1 else 2
    val perRow = ceil(tubeCount / rows.toFloat()).toInt()
    val slotWidth = width / perRow
    val rowGapFactor = 0.6f
    val ballByHeight = height / (rows * (capacity + 2.0f) + (rows - 1) * rowGapFactor)
    val ball = min(ballByHeight, slotWidth * 0.62f)

    val tubeWidth = ball * 1.25f
    val tubeHeight = ball * capacity + ball * 0.6f
    val liftSpace = ball * 1.4f
    val block = liftSpace + tubeHeight
    val rowGap = ball * rowGapFactor
    val totalHeight = rows * block + (rows - 1) * rowGap
    val top = (height - totalHeight) / 2f

    val tubes = ArrayList<Rect>(tubeCount)
    val hits = ArrayList<Rect>(tubeCount)
    for (i in 0 until tubeCount) {
        val row = i / perRow
        val col = i % perRow
        val inRow = min(perRow, tubeCount - row * perRow)
        val rowStart = (width - inRow * slotWidth) / 2f
        val cx = rowStart + slotWidth * (col + 0.5f)
        val tubeTop = top + row * (block + rowGap) + liftSpace
        tubes.add(Rect(cx - tubeWidth / 2f, tubeTop, cx + tubeWidth / 2f, tubeTop + tubeHeight))
        hits.add(Rect(cx - slotWidth / 2f, tubeTop - liftSpace, cx + slotWidth / 2f, tubeTop + tubeHeight + ball * 0.3f))
    }
    return BoardLayout(tubes, hits, ball)
}

private fun slotCenter(tube: Rect, ball: Float, slot: Int): Offset =
    Offset(tube.center.x, tube.bottom - ball * 0.3f - ball * (slot + 0.5f))

private fun liftCenter(tube: Rect, ball: Float): Offset =
    Offset(tube.center.x, tube.top - ball * 0.75f)

private fun lerpOffset(a: Offset, b: Offset, t: Float): Offset =
    Offset(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)

private fun quadratic(a: Offset, c: Offset, b: Offset, t: Float): Offset {
    val u = 1f - t
    return Offset(
        u * u * a.x + 2 * u * t * c.x + t * t * b.x,
        u * u * a.y + 2 * u * t * c.y + t * t * b.y,
    )
}

private fun DrawScope.drawTube(rect: Rect, ball: Float) {
    val corner = CornerRadius(rect.width / 2f)
    drawRoundRect(
        color = Color.White.copy(alpha = 0.07f),
        topLeft = rect.topLeft,
        size = rect.size,
        cornerRadius = corner,
    )
    drawRoundRect(
        color = Color.White.copy(alpha = 0.55f),
        topLeft = rect.topLeft,
        size = rect.size,
        cornerRadius = corner,
        style = Stroke(width = ball * 0.07f),
    )
}

private fun DrawScope.drawBall(
    center: Offset,
    radius: Float,
    colorId: Int,
    colorBlind: Boolean,
    textMeasurer: TextMeasurer,
) {
    val color = BallColors[colorId % BallColors.size]
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(lerp(color, Color.White, 0.45f), color, lerp(color, Color.Black, 0.35f)),
            center = center + Offset(-radius * 0.35f, -radius * 0.35f),
            radius = radius * 1.6f,
        ),
        radius = radius,
        center = center,
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.45f),
        radius = radius * 0.22f,
        center = center + Offset(-radius * 0.35f, -radius * 0.38f),
    )
    if (colorBlind) {
        val symbol = BallSymbols[colorId % BallSymbols.size]
        val ink = if (color.luminance() > 0.5f) Color(0xFF1A1A1A) else Color.White
        val layout = textMeasurer.measure(symbol, TextStyle(color = ink, fontSize = (radius * 0.95f).toSp()))
        drawText(
            textLayoutResult = layout,
            topLeft = center - Offset(layout.size.width / 2f, layout.size.height / 2f),
        )
    }
}
