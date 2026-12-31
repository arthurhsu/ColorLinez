package com.resomi.tinygamez.colorlinez.ui.game

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.resomi.tinygamez.colorlinez.R
import com.resomi.tinygamez.colorlinez.ui.theme.ColorLinezTheme
import com.resomi.tinygamez.colorlinez.ui.theme.LocalBoardColors

/** Stable test-tag constants for the Game Over dialog. */
object GameOverDialogTestTags {
    const val DIALOG: String = "dialog_game_over"
    const val BTN_NEW_GAME: String = "btn_game_over_new_game"
}

/**
 * Non-dismissible single-action Game Over dialog.
 *
 * Displays a pulsing golden trophy, congratulatory headline, delta subtitle, and one-shot
 * [ConfettiOverlay] when [isNewBest] is true.
 */
@Composable
fun GameOverDialog(
    score: Int,
    bestScore: Int,
    prevBestBeforeRun: Int,
    isNewBest: Boolean,
    confettiEventId: Long?,
    onConfettiFinished: (Long) -> Unit,
    onStartNewGame: () -> Unit,
    onToggleMute: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
        ),
    ) {
        val dialogFocusRequester = remember { FocusRequester() }
        val newGameFocusRequester = remember { FocusRequester() }
        val windowInfo = LocalWindowInfo.current

        LaunchedEffect(windowInfo.isWindowFocused) {
            if (windowInfo.isWindowFocused) {
                runCatching { dialogFocusRequester.requestFocus() }
                runCatching { newGameFocusRequester.requestFocus() }
            }
        }

        Box(
            modifier = modifier
                .fillMaxSize()
                .globalGameShortcuts(
                    onNewGame = onStartNewGame,
                    onToggleMute = onToggleMute,
                )
                .focusRequester(dialogFocusRequester)
                .focusable(),
            contentAlignment = Alignment.Center,
        ) {
            if (isNewBest && confettiEventId != null) {
                ConfettiOverlay(
                    confettiEventId = confettiEventId,
                    onFinished = { onConfettiFinished(confettiEventId) },
                    modifier = Modifier.fillMaxSize(),
                )
            }

            Box(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                GameOverDialogCard(
                    score = score,
                    bestScore = bestScore,
                    prevBestBeforeRun = prevBestBeforeRun,
                    isNewBest = isNewBest,
                    onStartNewGame = onStartNewGame,
                    newGameFocusRequester = newGameFocusRequester,
                )
            }
        }
    }
}

@Composable
internal fun GameOverDialogCard(
    score: Int,
    bestScore: Int,
    prevBestBeforeRun: Int,
    isNewBest: Boolean,
    onStartNewGame: () -> Unit,
    newGameFocusRequester: FocusRequester? = null,
    modifier: Modifier = Modifier,
) {

    val title = if (isNewBest) "Congratulations!" else "Game Over"
    val delta = score - prevBestBeforeRun
    val subtitle = when {
        !isNewBest -> "The board is completely full."
        prevBestBeforeRun > 0 && delta > 0 ->
            "You set a new high score — +$delta above your previous best!"
        else -> "Amazing run! You set a brand new high score!"
    }

    Surface(
        modifier = modifier
            .widthIn(max = 336.dp)
            .fillMaxWidth()
            .testTag(GameOverDialogTestTags.DIALOG),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shadowElevation = 12.dp,
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (isNewBest) {
                HighScoreTrophyHero()
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                GameOverStatCard(
                    label = "SCORE",
                    value = score.toString(),
                    modifier = Modifier.weight(1f),
                )
                GameOverStatCard(
                    label = "BEST",
                    value = bestScore.toString(),
                    modifier = Modifier.weight(1f),
                )
            }

            val buttonFocusModifier = if (newGameFocusRequester != null) {
                Modifier.focusRequester(newGameFocusRequester)
            } else {
                Modifier
            }
            Button(
                onClick = onStartNewGame,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .then(buttonFocusModifier)
                    .testTag(GameOverDialogTestTags.BTN_NEW_GAME),
                shape = RoundedCornerShape(999.dp),
                contentPadding = PaddingValues(vertical = 12.dp, horizontal = 16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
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
private fun HighScoreTrophyHero() {
    val boardColors = LocalBoardColors.current
    val pulseTransition = rememberInfiniteTransition(label = "high_score_trophy_pulse")
    val pulseState = pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "trophy_pulse",
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .drawBehind {
                    val p = pulseState.value
                    val baseRadius = size.minDimension * 0.44f
                    val ringRadius = baseRadius + 8.dp.toPx() * p
                    drawCircle(
                        color = boardColors.goldRing.copy(alpha = boardColors.goldRing.alpha * (1f - 0.5f * p)),
                        radius = ringRadius,
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .graphicsLayer {
                        val scale = 1f + 0.06f * pulseState.value
                        scaleX = scale
                        scaleY = scale
                    }
                    .clip(CircleShape)
                    .background(boardColors.goldBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_trophy),
                    contentDescription = null,
                    tint = boardColors.goldFg,
                    modifier = Modifier.size(32.dp),
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(999.dp),
            color = boardColors.goldBg,
        ) {
            Text(
                text = "★ NEW HIGH SCORE ★",
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp,
                ),
                color = boardColors.goldFg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun GameOverStatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum",
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Preview(name = "GameOver Normal Light", showBackground = true, widthDp = 390, heightDp = 640)
@Composable
fun GameOverNormalPreview() {
    ColorLinezTheme(darkTheme = false) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.scrim)
                .padding(16.dp),
            contentAlignment = Alignment.Center,
        ) {
            GameOverDialogCard(
                score = 128,
                bestScore = 340,
                prevBestBeforeRun = 340,
                isNewBest = false,
                onStartNewGame = {},
            )
        }
    }
}

@Preview(name = "GameOver High Score Dark", showBackground = true, widthDp = 390, heightDp = 640)
@Composable
fun GameOverHighScorePreview() {
    ColorLinezTheme(darkTheme = true) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.scrim)
                .padding(16.dp),
            contentAlignment = Alignment.Center,
        ) {
            GameOverDialogCard(
                score = 412,
                bestScore = 412,
                prevBestBeforeRun = 340,
                isNewBest = true,
                onStartNewGame = {},
            )
        }
    }
}
