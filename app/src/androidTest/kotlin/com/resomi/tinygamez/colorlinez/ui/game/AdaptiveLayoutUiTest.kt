package com.resomi.tinygamez.colorlinez.ui.game

import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.resomi.tinygamez.colorlinez.domain.BallColor
import com.resomi.tinygamez.colorlinez.domain.Board
import com.resomi.tinygamez.colorlinez.domain.GridPos
import com.resomi.tinygamez.colorlinez.ui.theme.ColorLinezTheme
import kotlin.math.abs
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

private const val ROOT_TAG: String = "adaptive_test_root"

class AdaptiveLayoutUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun phonePortraitLayoutIsSquareAndUnclipped() {
        assertViewportLayout(width = 390.dp, height = 844.dp)
    }

    @Test
    fun phoneLandscapeLayoutIsSquareAndUnclipped() {
        assertViewportLayout(width = 844.dp, height = 390.dp)
    }

    @Test
    fun foldableUnfoldedLayoutIsSquareAndUnclipped() {
        assertViewportLayout(width = 674.dp, height = 840.dp)
    }

    @Test
    fun tabletLayoutIsSquareAndUnclipped() {
        assertViewportLayout(width = 1024.dp, height = 768.dp)
    }

    @Test
    fun desktopLayoutShowsControlsCardAndBottomNewGame() {
        assertViewportLayout(width = 1280.dp, height = 800.dp)
        composeRule.onNodeWithText("Desktop Controls").assertIsDisplayed()
        composeRule.onNodeWithTag(HudTestTags.BTN_BOTTOM_NEW_GAME).assertIsDisplayed()
    }

    @Test
    fun bookHingePostureKeepsBoardClearOfPhysicalCrease() {
        val hinge = HingeLayout(
            orientation = HingeOrientation.VERTICAL,
            startEdgeDp = 408.dp,
            thicknessDp = 24.dp,
        )
        assertViewportLayout(width = 840.dp, height = 674.dp, hingeLayout = hinge)

        val rootBounds = composeRule.onNodeWithTag(ROOT_TAG).getBoundsInRoot()
        val boardBounds = composeRule.onNodeWithTag(BoardTestTags.BOARD_SURFACE).getBoundsInRoot()
        val hingeLeft = rootBounds.left + hinge.startEdgeDp
        val hingeRight = hingeLeft + hinge.thicknessDp
        val clearOfCrease =
            boardBounds.right <= hingeLeft + 1.dp || boardBounds.left >= hingeRight - 1.dp
        assertTrue(
            "Expected board [$boardBounds] to stay clear of vertical hinge [$hingeLeft..$hingeRight]",
            clearOfCrease,
        )
    }

    private fun assertViewportLayout(
        width: Dp,
        height: Dp,
        hingeLayout: HingeLayout? = null,
    ) {
        composeRule.setContent {
            DeviceConfigurationOverride(
                DeviceConfigurationOverride.ForcedSize(DpSize(width, height)),
            ) {
                ColorLinezTheme(darkTheme = false) {
                    GameScreenContent(
                        uiState = sampleLoadedUiState(),
                        hingeLayout = hingeLayout,
                        onCellActivated = {},
                        onToggleMute = {},
                        onStartNewGame = {},
                        onConfettiFinished = {},
                        modifier = Modifier.testTag(ROOT_TAG),
                    )
                }
            }
        }
        composeRule.waitForIdle()

        val rootBounds = composeRule.onNodeWithTag(ROOT_TAG).getBoundsInRoot()
        val boardNode = composeRule.onNodeWithTag(BoardTestTags.BOARD_SURFACE).assertIsDisplayed()
        val boardBounds = boardNode.getBoundsInRoot()

        assertTrue(
            "Expected positive square board at ${width}x${height}, got ${boardBounds.width}x${boardBounds.height}",
            boardBounds.width >= 150.dp && abs(boardBounds.width.value - boardBounds.height.value) <= 1.5f,
        )
        assertTrue(
            "Expected board [$boardBounds] inside viewport [$rootBounds]",
            boardBounds.left >= rootBounds.left - 1.dp &&
                boardBounds.top >= rootBounds.top - 1.dp &&
                boardBounds.right <= rootBounds.right + 1.dp &&
                boardBounds.bottom <= rootBounds.bottom + 1.dp,
        )

        composeRule.onNodeWithTag(BoardTestTags.cell(0, 0)).assertIsDisplayed()
        composeRule.onNodeWithTag(BoardTestTags.cell(8, 8)).assertIsDisplayed()

        composeRule.onNodeWithTag(HudTestTags.SCORE).assertIsDisplayed()
        composeRule.onNodeWithTag(HudTestTags.BEST).assertIsDisplayed()
        composeRule.onNodeWithTag(HudTestTags.NEXT).assertIsDisplayed()
        composeRule.onNodeWithTag(HudTestTags.STATUS).assertIsDisplayed()
        composeRule.onNodeWithTag(HudTestTags.FREE).assertIsDisplayed()

        for (tag in listOf(HudTestTags.BTN_MUTE, HudTestTags.BTN_RULES, HudTestTags.BTN_RESTART)) {
            val buttonBounds = composeRule.onNodeWithTag(tag).assertIsDisplayed().getBoundsInRoot()
            assertTrue(
                "Expected $tag touch target >= 48dp at ${width}x${height}, got ${buttonBounds.width}x${buttonBounds.height}",
                buttonBounds.width >= 47.dp && buttonBounds.height >= 47.dp,
            )
            assertTrue(
                "Expected $tag [$buttonBounds] inside viewport [$rootBounds]",
                buttonBounds.left >= rootBounds.left - 1.dp &&
                    buttonBounds.top >= rootBounds.top - 1.dp &&
                    buttonBounds.right <= rootBounds.right + 1.dp &&
                    buttonBounds.bottom <= rootBounds.bottom + 1.dp,
            )
        }
    }

    private fun sampleLoadedUiState(): GameUiState = GameUiState(
        board = Board.EMPTY.withCells(
            mapOf(
                GridPos(1, 3) to BallColor.CYAN,
                GridPos(2, 6) to BallColor.RED,
                GridPos(3, 6) to BallColor.GREEN,
                GridPos(6, 2) to BallColor.YELLOW,
                GridPos(7, 7) to BallColor.MAGENTA,
            ),
        ),
        nextColors = listOf(BallColor.RED, BallColor.BLUE, BallColor.BROWN),
        score = 128,
        bestScore = 340,
        prevBestBeforeRun = 340,
        statusMessage = GameUiState.STATUS_SELECT_BALL,
        isLoaded = true,
    )
}
