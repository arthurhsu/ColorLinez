package com.resomi.tinygamez.colorlinez.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.resomi.tinygamez.colorlinez.domain.BallColor

/** Theme-specific colors for the ColorLinez board, cells, focus rings, and gold highlights. */
@Immutable
data class ColorLinezBoardColors(
    val boardFrame: Color,
    val cellBg: Color,
    val cellAlt: Color,
    val cellBorder: Color,
    val cellHover: Color,
    val cellBlocked: Color,
    val goldBg: Color,
    val goldFg: Color,
    val goldRing: Color,
    val orbRim: Color,
    val kbFocusRing: Color,
)

val LightBoardColors = ColorLinezBoardColors(
    boardFrame = Color(0xFFDCE2EC),
    cellBg = Color(0xFFF8F9FC),
    cellAlt = Color(0xFFF2F4F9),
    cellBorder = Color(0xFFD5DCE7),
    cellHover = Color(0xFFE3ECF9),
    cellBlocked = Color(0xFFFBE9E7),
    goldBg = Color(0xFFFFF3CD),
    goldFg = Color(0xFF7A4F01),
    goldRing = Color(0x59F59E0B),
    orbRim = Color(0x2E0F172A),
    kbFocusRing = Color(0xFF111827),
)

val DarkBoardColors = ColorLinezBoardColors(
    boardFrame = Color(0xFF272D3B),
    cellBg = Color(0xFF1A1F2B),
    cellAlt = Color(0xFF1F2533),
    cellBorder = Color(0xFF2E3648),
    cellHover = Color(0xFF28344E),
    cellBlocked = Color(0xFF382128),
    goldBg = Color(0xFF3D2E0A),
    goldFg = Color(0xFFFDE047),
    goldRing = Color(0x61FACC15),
    orbRim = Color(0x42FFFFFF),
    kbFocusRing = Color(0xFFFFFFFF),
)

val LocalBoardColors = staticCompositionLocalOf { LightBoardColors }

/** High-contrast 4-stop glossy sphere palette (`hi` specular, `mid` body, `lo` shadow, `rim` Fresnel). */
@Immutable
data class OrbPalette(
    val hi: Color,
    val mid: Color,
    val lo: Color,
    val rim: Color,
)

private val RedOrbPalette = OrbPalette(
    hi = Color(0xFFFFB3B3),
    mid = Color(0xFFF42A2A),
    lo = Color(0xFF9A0814),
    rim = Color(0xFFC61C24),
)

private val YellowOrbPalette = OrbPalette(
    hi = Color(0xFFFFFDF0),
    mid = Color(0xFFFFD426),
    lo = Color(0xFFB88900),
    rim = Color(0xFFCFA000),
)

private val BlueOrbPalette = OrbPalette(
    hi = Color(0xFF90B8FF),
    mid = Color(0xFF1E4FD8),
    lo = Color(0xFF091E6E),
    rim = Color(0xFF2A5BE0),
)

private val GreenOrbPalette = OrbPalette(
    hi = Color(0xFFD2FFD9),
    mid = Color(0xFF2ED857),
    lo = Color(0xFF0E7C28),
    rim = Color(0xFF22AE44),
)

private val CyanOrbPalette = OrbPalette(
    hi = Color(0xFFD6FDFF),
    mid = Color(0xFF00DAF2),
    lo = Color(0xFF00738A),
    rim = Color(0xFF00AEC4),
)

private val MagentaOrbPalette = OrbPalette(
    hi = Color(0xFFFAD0FF),
    mid = Color(0xFFD93BF5),
    lo = Color(0xFF760892),
    rim = Color(0xFFA922C4),
)

private val BrownOrbPalette = OrbPalette(
    hi = Color(0xFFEED2B8),
    mid = Color(0xFF593115),
    lo = Color(0xFF261104),
    rim = Color(0xFF7C4D2B),
)

fun BallColor.orbPalette(): OrbPalette = when (this) {
    BallColor.RED -> RedOrbPalette
    BallColor.YELLOW -> YellowOrbPalette
    BallColor.BLUE -> BlueOrbPalette
    BallColor.GREEN -> GreenOrbPalette
    BallColor.CYAN -> CyanOrbPalette
    BallColor.MAGENTA -> MagentaOrbPalette
    BallColor.BROWN -> BrownOrbPalette
}
