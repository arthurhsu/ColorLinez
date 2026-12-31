package com.resomi.tinygamez.colorlinez.ui.game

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
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.resomi.tinygamez.colorlinez.ui.theme.ColorLinezTheme

/** Stable test-tag constants for the Rules and Scoring dialog. */
object RulesDialogTestTags {
    const val DIALOG: String = "dialog_rules"
    const val BTN_CLOSE: String = "btn_rules_close"
    const val BTN_GOT_IT: String = "btn_rules_got_it"
}

private val SCORING_TIERS: List<Pair<String, String>> = listOf(
    "5" to "10",
    "6" to "18",
    "7" to "28",
    "8" to "40",
    "9+" to "54+",
)

/** Scrollable Material 3 dialog presenting gameplay rules, quadratic scoring, and controls. */
@Composable
fun RulesDialog(
    onDismissRequest: () -> Unit,
    onStartNewGame: () -> Unit = {},
    onToggleMute: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        val dialogFocusRequester = remember { FocusRequester() }
        val gotItFocusRequester = remember { FocusRequester() }
        val windowInfo = LocalWindowInfo.current

        LaunchedEffect(windowInfo.isWindowFocused) {
            if (windowInfo.isWindowFocused) {
                runCatching { dialogFocusRequester.requestFocus() }
                runCatching { gotItFocusRequester.requestFocus() }
            }
        }

        Box(
            modifier = modifier
                .globalGameShortcuts(
                    onNewGame = onStartNewGame,
                    onToggleMute = onToggleMute,
                )
                .dialogEscapeToDismiss(onDismissRequest = onDismissRequest)
                .focusRequester(dialogFocusRequester)
                .focusable()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            RulesDialogCard(
                onDismissRequest = onDismissRequest,
                gotItFocusRequester = gotItFocusRequester,
            )
        }
    }
}

@Composable
internal fun RulesDialogCard(
    onDismissRequest: () -> Unit,
    gotItFocusRequester: FocusRequester? = null,
    modifier: Modifier = Modifier,
) {
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        modifier = modifier
            .widthIn(max = 384.dp)
            .fillMaxWidth()
            .testTag(RulesDialogTestTags.DIALOG),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shadowElevation = 12.dp,
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "How to Play ColorLinez",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                IconButton(
                    onClick = onDismissRequest,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag(RulesDialogTestTags.BTN_CLOSE)
                        .semantics { contentDescription = "Close rules" },
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "✕",
                            modifier = Modifier.clearAndSetSemantics {},
                            color = onSurface,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                RuleBullet(
                    text = AnnotatedString(
                        "Tap a ball, then tap any reachable empty cell along an unblocked 4-way orthogonal path.",
                    ),
                )
                RuleBullet(
                    text = buildAnnotatedString {
                        append("Align ")
                        withStyle(SpanStyle(color = onSurface, fontWeight = FontWeight.SemiBold)) {
                            append("5 or more")
                        }
                        append(" same-color balls horizontally, vertically, or diagonally to clear them and earn an extra turn.")
                    },
                )
                RuleBullet(
                    text = buildAnnotatedString {
                        append("Otherwise, the computer places the ")
                        withStyle(SpanStyle(color = onSurface, fontWeight = FontWeight.SemiBold)) {
                            append("3 upcoming balls")
                        }
                        append(" shown in the Next tray. Lucky computer-formed lines also clear and score!")
                    },
                )
                RuleBullet(
                    text = AnnotatedString("Game ends when all 81 cells are filled."),
                )
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Quadratic Combo Scoring — n × (n − 3)",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = onSurface,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        SCORING_TIERS.forEach { (balls, points) ->
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surface,
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 6.dp, horizontal = 2.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Text(
                                        text = balls,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontFeatureSettings = "tnum",
                                        ),
                                        color = onSurfaceVariant,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = points,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum",
                                        ),
                                        color = onSurface,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = onSurface, fontWeight = FontWeight.SemiBold)) {
                        append("Desktop keys: ")
                    }
                    append("Arrow keys / WASD to navigate · Enter/Space to select or move · Ctrl+N new game · Ctrl+M mute.")
                },
                style = MaterialTheme.typography.bodySmall,
                color = onSurfaceVariant,
            )

            val buttonFocusModifier = if (gotItFocusRequester != null) {
                Modifier.focusRequester(gotItFocusRequester)
            } else {
                Modifier
            }
            Button(
                onClick = onDismissRequest,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .then(buttonFocusModifier)
                    .testTag(RulesDialogTestTags.BTN_GOT_IT),
                shape = RoundedCornerShape(999.dp),
                contentPadding = PaddingValues(vertical = 12.dp, horizontal = 16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            ) {
                Text(
                    text = "Got it",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun RuleBullet(text: AnnotatedString) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = "•",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = text,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Preview(name = "RulesDialog Light", showBackground = true, widthDp = 412, heightDp = 700)
@Composable
fun RulesDialogLightPreview() {
    ColorLinezTheme(darkTheme = false) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.scrim)
                .padding(16.dp),
            contentAlignment = Alignment.Center,
        ) {
            RulesDialogCard(onDismissRequest = {})
        }
    }
}

@Preview(name = "RulesDialog Compact Landscape Dark", showBackground = true, widthDp = 844, heightDp = 390)
@Composable
fun RulesDialogCompactLandscapePreview() {
    ColorLinezTheme(darkTheme = true) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.scrim)
                .padding(12.dp),
            contentAlignment = Alignment.Center,
        ) {
            RulesDialogCard(onDismissRequest = {})
        }
    }
}
