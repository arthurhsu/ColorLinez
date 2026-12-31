package com.resomi.tinygamez.colorlinez.ui.game

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.resomi.tinygamez.colorlinez.domain.BallColor
import com.resomi.tinygamez.colorlinez.ui.theme.ColorLinezTheme
import com.resomi.tinygamez.colorlinez.ui.theme.LocalBoardColors
import com.resomi.tinygamez.colorlinez.ui.theme.orbPalette
import kotlin.math.hypot

/**
 * Tactile 3D-shaded glossy sphere matching the approved ColorLinez palette.
 * Caches gradient brushes via [Modifier.drawWithCache] so animation frames avoid GC churn.
 */
@Composable
fun GlossyOrb(
    color: BallColor,
    modifier: Modifier = Modifier,
) {
    val palette = color.orbPalette()
    val rimColor = LocalBoardColors.current.orbRim

    Spacer(
        modifier = modifier.drawWithCache {
            val d = size.minDimension
            if (d <= 0f) {
                return@drawWithCache onDrawBehind {}
            }
            val radius = d / 2f
            val topLeft = Offset((size.width - d) / 2f, (size.height - d) / 2f)
            val sphereCenter = Offset(topLeft.x + radius, topLeft.y + radius)

            val shadowCenter = Offset(sphereCenter.x, sphereCenter.y + d * 0.06f)
            val shadowBrush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.55f to Color.Black.copy(alpha = 0.28f),
                    1.00f to Color.Transparent,
                ),
                center = shadowCenter,
                radius = radius * 1.08f,
            )

            // Matches CSS `radial-gradient(circle at 31% 27%, ...)` farthest-corner distance.
            val gradientCenter = Offset(topLeft.x + 0.31f * d, topLeft.y + 0.27f * d)
            val farthestCornerRadius = hypot(0.69f, 0.73f) * d
            val bodyBrush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.00f to palette.hi,
                    0.37f to palette.mid,
                    0.65f to palette.lo,
                    0.79f to palette.rim,
                    1.00f to palette.rim,
                ),
                center = gradientCenter,
                radius = farthestCornerRadius,
            )

            val specWidth = 0.34f * d
            val specHeight = 0.21f * d
            val specCenter = Offset(topLeft.x + 0.35f * d, topLeft.y + 0.235f * d)
            val specTopLeft = Offset(specCenter.x - specWidth / 2f, specCenter.y - specHeight / 2f)
            val specBrush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.00f to Color.White.copy(alpha = 0.88f),
                    0.75f to Color.Transparent,
                    1.00f to Color.Transparent,
                ),
                center = specCenter,
                radius = specWidth * 0.65f,
            )

            val rimStrokePx = 1.dp.toPx()
            val rimStroke = Stroke(width = rimStrokePx)

            onDrawBehind {
                drawCircle(
                    brush = shadowBrush,
                    radius = radius * 1.08f,
                    center = shadowCenter,
                )
                drawCircle(
                    brush = bodyBrush,
                    radius = radius,
                    center = sphereCenter,
                )
                rotate(degrees = -28f, pivot = specCenter) {
                    drawOval(
                        brush = specBrush,
                        topLeft = specTopLeft,
                        size = Size(specWidth, specHeight),
                    )
                }
                drawCircle(
                    color = rimColor,
                    radius = (radius - rimStrokePx / 2f).coerceAtLeast(0f),
                    center = sphereCenter,
                    style = rimStroke,
                )
            }
        },
    )
}

@Composable
private fun GlossyOrbPaletteStrip() {
    val boardColors = LocalBoardColors.current
    val previewOrder = listOf(
        BallColor.RED,
        BallColor.BROWN,
        BallColor.GREEN,
        BallColor.YELLOW,
        BallColor.CYAN,
        BallColor.BLUE,
        BallColor.MAGENTA,
    )
    Row(
        modifier = Modifier
            .background(boardColors.boardFrame)
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        for (ballColor in previewOrder) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(boardColors.cellBg, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center,
            ) {
                GlossyOrb(color = ballColor, modifier = Modifier.size(32.dp))
            }
        }
    }
}

@Preview(name = "GlossyOrb Palette Light", showBackground = true)
@Composable
fun GlossyOrbPaletteLightPreview() {
    ColorLinezTheme(darkTheme = false) {
        GlossyOrbPaletteStrip()
    }
}

@Preview(name = "GlossyOrb Palette Dark", showBackground = true)
@Composable
fun GlossyOrbPaletteDarkPreview() {
    ColorLinezTheme(darkTheme = true) {
        GlossyOrbPaletteStrip()
    }
}
