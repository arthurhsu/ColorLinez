package com.resomi.tinygamez.colorlinez.ui.game

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.resomi.tinygamez.colorlinez.domain.BallColor
import com.resomi.tinygamez.colorlinez.ui.theme.ColorLinezTheme
import com.resomi.tinygamez.colorlinez.ui.theme.orbPalette
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

private const val CONFETTI_PIECE_COUNT: Int = 34
private const val CONFETTI_DURATION_MS: Int = 1900

/** Six bright ball mid colors plus white (excluding Brown for high-contrast festive burst). */
private val ConfettiPalette: List<Color> = listOf(
    BallColor.RED.orbPalette().mid,
    BallColor.YELLOW.orbPalette().mid,
    BallColor.BLUE.orbPalette().mid,
    BallColor.GREEN.orbPalette().mid,
    BallColor.CYAN.orbPalette().mid,
    BallColor.MAGENTA.orbPalette().mid,
    Color.White,
)

private data class ConfettiPiece(
    val startXFraction: Float,
    val driftXFraction: Float,
    val swayAmplitudeFraction: Float,
    val delayFraction: Float,
    val durationFraction: Float,
    val widthDp: Float,
    val heightDp: Float,
    val initialRotationDeg: Float,
    val spinDeg: Float,
    val isCircle: Boolean,
    val color: Color,
)

private fun generateConfettiPieces(seed: Long): List<ConfettiPiece> {
    val rng = Random(seed)
    return List(CONFETTI_PIECE_COUNT) { index ->
        val delay = rng.nextFloat() * 0.26f
        val maxDuration = (1f - delay).coerceAtLeast(0.45f)
        val duration = (0.56f + rng.nextFloat() * 0.18f).coerceAtMost(maxDuration)
        ConfettiPiece(
            startXFraction = 0.06f + rng.nextFloat() * 0.88f,
            driftXFraction = (rng.nextFloat() - 0.5f) * 0.26f,
            swayAmplitudeFraction = 0.015f + rng.nextFloat() * 0.025f,
            delayFraction = delay,
            durationFraction = duration,
            widthDp = 6f + rng.nextFloat() * 5f,
            heightDp = 9f + rng.nextFloat() * 6f,
            initialRotationDeg = rng.nextFloat() * 360f,
            spinDeg = (if (rng.nextBoolean()) 1f else -1f) * (320f + rng.nextFloat() * 340f),
            isCircle = index % 5 == 0,
            color = ConfettiPalette[index % ConfettiPalette.size],
        )
    }
}

/**
 * One-shot 34-piece Compose Canvas confetti burst keyed on [confettiEventId].
 *
 * Calls [onFinished] once the animation completes so callers can consume the event ID
 * and prevent replays on configuration changes.
 */
@Composable
fun ConfettiOverlay(
    confettiEventId: Long,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentOnFinished by rememberUpdatedState(onFinished)
    val pieces = remember(confettiEventId) { generateConfettiPieces(confettiEventId) }
    val progress = remember(confettiEventId) { Animatable(0f) }

    LaunchedEffect(confettiEventId) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = CONFETTI_DURATION_MS,
                easing = LinearEasing,
            ),
        )
        currentOnFinished()
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        drawConfettiPieces(
            pieces = pieces,
            elapsed = progress.value,
        )
    }
}

private fun DrawScope.drawConfettiPieces(
    pieces: List<ConfettiPiece>,
    elapsed: Float,
) {
    if (size.width <= 0f || size.height <= 0f) return
    val topMarginPx = 24.dp.toPx()
    val travelHeightPx = size.height + topMarginPx * 2f

    for (piece in pieces) {
        if (elapsed < piece.delayFraction) continue
        val localT = (elapsed - piece.delayFraction) / piece.durationFraction
        if (localT >= 1f) continue

        val alpha = when {
            localT < 0.08f -> localT / 0.08f
            localT > 0.78f -> ((1f - localT) / 0.22f).coerceIn(0f, 1f)
            else -> 1f
        }
        if (alpha <= 0f) continue

        val sway = sin(localT * 2.0 * PI).toFloat() * piece.swayAmplitudeFraction
        val cx = size.width * (piece.startXFraction + piece.driftXFraction * localT + sway)
        val fallCurve = localT * localT * 0.55f + localT * 0.45f
        val cy = -topMarginPx + travelHeightPx * fallCurve
        val wPx = piece.widthDp.dp.toPx()
        val hPx = piece.heightDp.dp.toPx()
        val rotation = piece.initialRotationDeg + piece.spinDeg * localT
        val drawColor = piece.color.copy(alpha = alpha)

        withTransform({
            rotate(degrees = rotation, pivot = Offset(cx, cy))
        }) {
            if (piece.isCircle) {
                drawCircle(
                    color = drawColor,
                    radius = wPx * 0.5f,
                    center = Offset(cx, cy),
                )
            } else {
                drawRoundRect(
                    color = drawColor,
                    topLeft = Offset(cx - wPx * 0.5f, cy - hPx * 0.5f),
                    size = Size(wPx, hPx),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                )
            }
        }
    }
}

@Preview(name = "ConfettiOverlay Burst", showBackground = true, widthDp = 390, heightDp = 640)
@Composable
fun ConfettiOverlayPreview() {
    val pieces = remember { generateConfettiPieces(seed = 42L) }
    ColorLinezTheme(darkTheme = true) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.scrim),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawConfettiPieces(pieces = pieces, elapsed = 0.45f)
            }
        }
    }
}
