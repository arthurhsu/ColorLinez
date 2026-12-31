package com.resomi.tinygamez.colorlinez.ui.game

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.resomi.tinygamez.colorlinez.R
import com.resomi.tinygamez.colorlinez.domain.BallColor
import com.resomi.tinygamez.colorlinez.ui.theme.ColorLinezTheme

/** Stable test-tag constants for HUD elements and toolbar controls. */
object HudTestTags {
    const val SCORE: String = "hud_score"
    const val BEST: String = "hud_best"
    const val NEXT: String = "hud_next"
    const val STATUS: String = "hud_status"
    const val FREE: String = "hud_free"
    const val BTN_MUTE: String = "btn_mute"
    const val BTN_RULES: String = "btn_rules"
    const val BTN_RESTART: String = "btn_restart"
    const val BTN_BOTTOM_NEW_GAME: String = "btn_bottom_new_game"
}

private val BrandDotBrush = Brush.linearGradient(
    colors = listOf(
        Color(0xFFF42A2A),
        Color(0xFFFFD426),
        Color(0xFF1E4FD8),
    ),
)

/** Top application bar with ColorLinez brand title and 48dp accessible action buttons. */
@Composable
fun ColorLinezTopBar(
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    onOpenRules: () -> Unit,
    onStartNewGame: () -> Unit,
    isCompact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f),
        ) {
            Box(
                modifier = Modifier
                    .size(if (isCompact) 11.dp else 13.dp)
                    .clip(CircleShape)
                    .background(BrandDotBrush),
            )
            Text(
                text = "ColorLinez",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = if (isCompact) 17.sp else 20.sp,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }

        ActionButtonsRow(
            isMuted = isMuted,
            onToggleMute = onToggleMute,
            onOpenRules = onOpenRules,
            onStartNewGame = onStartNewGame,
            compactVisual = isCompact,
        )
    }
}

/** Three-column Score / Next 3 / Best HUD strip used in stacked and tabletop postures. */
@Composable
fun StackedHudStrip(
    score: Int,
    bestScore: Int,
    nextColors: List<BallColor>,
    nextOrbSize: Dp,
    isCompactHeight: Boolean,
    modifier: Modifier = Modifier,
) {
    val cardHorizontalPadding = if (isCompactHeight) 8.dp else 12.dp
    val cardVerticalPadding = if (isCompactHeight) 4.dp else 8.dp
    val valueFontSize = if (isCompactHeight) 16.sp else 18.sp
    val cardShape = RoundedCornerShape(16.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            shape = cardShape,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(
                        horizontal = cardHorizontalPadding,
                        vertical = cardVerticalPadding,
                    ),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.Start,
            ) {
                Text(
                    text = "Score",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = score.toString(),
                    modifier = Modifier.testTag(HudTestTags.SCORE),
                    style = tabularNumberStyle(valueFontSize),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Surface(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            shape = cardShape,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(
                        horizontal = cardHorizontalPadding,
                        vertical = cardVerticalPadding,
                    ),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "Next",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                NextBallsRow(
                    nextColors = nextColors,
                    orbSize = nextOrbSize,
                    spacing = 4.dp,
                    modifier = Modifier.testTag(HudTestTags.NEXT),
                )
            }
        }

        Surface(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            shape = cardShape,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(
                        horizontal = cardHorizontalPadding,
                        vertical = cardVerticalPadding,
                    ),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.End,
            ) {
                Text(
                    text = "Best",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = bestScore.toString(),
                    modifier = Modifier.testTag(HudTestTags.BEST),
                    style = tabularNumberStyle(valueFontSize),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Bottom status pill and remaining free-cells badge used in stacked and tabletop modes. */
@Composable
fun StackedFooterBar(
    statusMessage: String,
    freeCells: Int,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            modifier = Modifier
                .weight(1f, fill = false)
                .semantics { liveRegion = LiveRegionMode.Polite },
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Text(
                text = statusMessage,
                modifier = Modifier
                    .testTag(HudTestTags.STATUS)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Surface(
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Text(
                text = "$freeCells free",
                modifier = Modifier
                    .testTag(HudTestTags.FREE)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = FontFamily.Monospace,
                    fontFeatureSettings = "tnum",
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

/** Scrollable side HUD panel used in wide landscape, tablet, desktop, and book-hinge layouts. */
@Composable
fun SideHudPanel(
    score: Int,
    bestScore: Int,
    nextColors: List<BallColor>,
    freeCells: Int,
    statusMessage: String,
    isMuted: Boolean,
    metrics: AdaptiveLayoutMetrics,
    onToggleMute: () -> Unit,
    onOpenRules: () -> Unit,
    onStartNewGame: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cardPadding = if (metrics.isCompactHeight) 10.dp else 12.dp
    val cardShape = RoundedCornerShape(16.dp)
    val showEmbeddedHeader = metrics.topBarHeight == 0.dp

    Column(
        modifier = modifier
            .width(metrics.sidePanelWidth)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (showEmbeddedHeader) {
            CompactSideHeader(
                isMuted = isMuted,
                stackVertically = metrics.stackCompactSideHeader,
                onToggleMute = onToggleMute,
                onOpenRules = onOpenRules,
                onStartNewGame = onStartNewGame,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                modifier = Modifier.weight(1f),
                shape = cardShape,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Column(modifier = Modifier.padding(cardPadding)) {
                    Text(
                        text = "Score",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = score.toString(),
                        modifier = Modifier.testTag(HudTestTags.SCORE),
                        style = tabularNumberStyle(20.sp),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Surface(
                modifier = Modifier.weight(1f),
                shape = cardShape,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Column(modifier = Modifier.padding(cardPadding)) {
                    Text(
                        text = "Best",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = bestScore.toString(),
                        modifier = Modifier.testTag(HudTestTags.BEST),
                        style = tabularNumberStyle(20.sp),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = cardShape,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            Column(
                modifier = Modifier.padding(cardPadding),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Next 3",
                        modifier = Modifier.weight(1f, fill = false),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "$freeCells free",
                        modifier = Modifier.testTag(HudTestTags.FREE),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
                NextBallsRow(
                    nextColors = nextColors,
                    orbSize = metrics.nextOrbSize,
                    spacing = 12.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(HudTestTags.NEXT),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                )
            }
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .semantics { liveRegion = LiveRegionMode.Polite },
            shape = cardShape,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            Text(
                text = statusMessage,
                modifier = Modifier
                    .testTag(HudTestTags.STATUS)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (metrics.isDesktopLike) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = cardShape,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = "Desktop Controls",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Click or Arrow keys + Enter",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "Ctrl+N New Game · Ctrl+M Mute",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        if (metrics.showBottomNewGameButton) {
            Button(
                onClick = onStartNewGame,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(HudTestTags.BTN_BOTTOM_NEW_GAME),
                shape = RoundedCornerShape(999.dp),
                contentPadding = PaddingValues(vertical = 10.dp, horizontal = 16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
            ) {
                Text(
                    text = "Start a new game",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun CompactSideHeader(
    isMuted: Boolean,
    stackVertically: Boolean,
    onToggleMute: () -> Unit,
    onOpenRules: () -> Unit,
    onStartNewGame: () -> Unit,
) {
    if (stackVertically) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(BrandDotBrush),
                )
                Text(
                    text = "ColorLinez",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            ActionButtonsRow(
                isMuted = isMuted,
                onToggleMute = onToggleMute,
                onOpenRules = onOpenRules,
                onStartNewGame = onStartNewGame,
                compactVisual = true,
            )
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "ColorLinez",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
            ActionButtonsRow(
                isMuted = isMuted,
                onToggleMute = onToggleMute,
                onOpenRules = onOpenRules,
                onStartNewGame = onStartNewGame,
                compactVisual = true,
            )
        }
    }
}

@Composable
private fun ActionButtonsRow(
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    onOpenRules: () -> Unit,
    onStartNewGame: () -> Unit,
    compactVisual: Boolean,
) {
    val visualSize = if (compactVisual) 36.dp else 40.dp
    val iconSize = if (compactVisual) 18.dp else 20.dp

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        HudActionIconButton(
            iconRes = if (isMuted) R.drawable.ic_volume_off else R.drawable.ic_volume_up,
            contentDescription = if (isMuted) "Unmute sound and haptics" else "Mute sound and haptics",
            testTag = HudTestTags.BTN_MUTE,
            iconTint = if (isMuted) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            visualSize = visualSize,
            iconSize = iconSize,
            onClick = onToggleMute,
        )
        HudActionIconButton(
            iconRes = R.drawable.ic_help,
            contentDescription = "Rules and scoring",
            testTag = HudTestTags.BTN_RULES,
            iconTint = MaterialTheme.colorScheme.onSurface,
            visualSize = visualSize,
            iconSize = iconSize,
            onClick = onOpenRules,
        )
        HudActionIconButton(
            iconRes = R.drawable.ic_refresh,
            contentDescription = "Start a new game",
            testTag = HudTestTags.BTN_RESTART,
            iconTint = MaterialTheme.colorScheme.onSurface,
            visualSize = visualSize,
            iconSize = iconSize,
            onClick = onStartNewGame,
        )
    }
}

@Composable
private fun HudActionIconButton(
    @DrawableRes iconRes: Int,
    contentDescription: String,
    testTag: String,
    iconTint: Color,
    visualSize: Dp,
    iconSize: Dp,
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(48.dp)
            .testTag(testTag),
    ) {
        Box(
            modifier = Modifier
                .size(visualSize)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outline), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier.size(iconSize),
            )
        }
    }
}

@Composable
private fun NextBallsRow(
    nextColors: List<BallColor>,
    orbSize: Dp,
    spacing: Dp,
    modifier: Modifier = Modifier,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.spacedBy(spacing, Alignment.CenterHorizontally),
) {
    val description = if (nextColors.isEmpty()) {
        "No upcoming balls"
    } else {
        "Next balls: " + nextColors.joinToString(", ") { it.name.lowercase() }
    }
    Row(
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = description
        },
        horizontalArrangement = horizontalArrangement,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        nextColors.forEach { color ->
            GlossyOrb(
                color = color,
                modifier = Modifier.size(orbSize),
            )
        }
    }
}

private fun tabularNumberStyle(fontSize: TextUnit): TextStyle = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontWeight = FontWeight.Bold,
    fontSize = fontSize,
    fontFeatureSettings = "tnum",
)

@Preview(name = "HUD Phone Portrait Light", showBackground = true, widthDp = 390)
@Composable
fun HudPhonePortraitPreview() {
    ColorLinezTheme(darkTheme = false) {
        Column(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.background)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ColorLinezTopBar(
                isMuted = false,
                onToggleMute = {},
                onOpenRules = {},
                onStartNewGame = {},
            )
            StackedHudStrip(
                score = 128,
                bestScore = 340,
                nextColors = listOf(BallColor.RED, BallColor.CYAN, BallColor.GREEN),
                nextOrbSize = 20.dp,
                isCompactHeight = false,
            )
            StackedFooterBar(
                statusMessage = "Select a ball to move",
                freeCells = 67,
            )
        }
    }
}

@Preview(name = "HUD Phone Landscape Dark", showBackground = true, widthDp = 264)
@Composable
fun HudPhoneLandscapePreview() {
    val metrics = AdaptiveLayoutMetrics.compute(maxWidth = 844.dp, maxHeight = 390.dp)
    ColorLinezTheme(darkTheme = true) {
        Box(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.background)
                .padding(10.dp),
        ) {
            SideHudPanel(
                score = 42,
                bestScore = 180,
                nextColors = listOf(BallColor.YELLOW, BallColor.BROWN, BallColor.MAGENTA),
                freeCells = 54,
                statusMessage = "Tap a reachable empty cell",
                isMuted = true,
                metrics = metrics,
                onToggleMute = {},
                onOpenRules = {},
                onStartNewGame = {},
            )
        }
    }
}

@Preview(name = "HUD Desktop Side Panel Light", showBackground = true, widthDp = 300)
@Composable
fun HudDesktopSidePanelPreview() {
    val metrics = AdaptiveLayoutMetrics.compute(maxWidth = 1280.dp, maxHeight = 800.dp)
    ColorLinezTheme(darkTheme = false) {
        Box(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.background)
                .padding(12.dp),
        ) {
            SideHudPanel(
                score = 210,
                bestScore = 512,
                nextColors = listOf(BallColor.BLUE, BallColor.RED, BallColor.CYAN),
                freeCells = 41,
                statusMessage = "Cleared 6 (+18)! Extra turn",
                isMuted = false,
                metrics = metrics,
                onToggleMute = {},
                onOpenRules = {},
                onStartNewGame = {},
            )
        }
    }
}
