package com.resomi.tinygamez.colorlinez.ui.game

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.withKeyDown
import com.resomi.tinygamez.colorlinez.audio.NoOpSoundEffectsPlayer
import com.resomi.tinygamez.colorlinez.data.ActiveGameSnapshot
import com.resomi.tinygamez.colorlinez.data.GameStorage
import com.resomi.tinygamez.colorlinez.data.LoadedGameState
import com.resomi.tinygamez.colorlinez.domain.BallColor
import com.resomi.tinygamez.colorlinez.domain.Board
import com.resomi.tinygamez.colorlinez.domain.GridPos
import com.resomi.tinygamez.colorlinez.ui.theme.ColorLinezTheme
import kotlin.random.Random
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalTestApi::class)
class GameScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun moveBallWithoutClearSpawnsThreeBalls() {
        val board = Board.EMPTY.withCell(GridPos(0, 0), BallColor.RED)
        val viewModel = createDeterministicViewModel(
            snapshot = ActiveGameSnapshot(
                board = board,
                nextColors = listOf(BallColor.BLUE, BallColor.GREEN, BallColor.YELLOW),
                score = 0,
                prevBestBeforeRun = 0,
                isGameOver = false,
            ),
            bestScore = 0,
        )

        setGameContent(viewModel)
        composeRule.onNodeWithTag(HudTestTags.FREE).assertTextEquals("80 free")

        composeRule.onNodeWithTag(BoardTestTags.cell(0, 0)).performClick()
        composeRule.onNodeWithTag(BoardTestTags.cell(0, 4)).performClick()

        composeRule.waitForIdle()
        composeRule.onNodeWithTag(HudTestTags.FREE).assertTextEquals("77 free")
    }

    @Test
    fun formingFiveInARowClearsAwardsPointsAndRefillsEmptyBoard() {
        val board = Board.EMPTY.withCells(
            mapOf(
                GridPos(4, 0) to BallColor.CYAN,
                GridPos(4, 1) to BallColor.CYAN,
                GridPos(4, 2) to BallColor.CYAN,
                GridPos(4, 3) to BallColor.CYAN,
                GridPos(0, 4) to BallColor.CYAN,
            ),
        )
        val viewModel = createDeterministicViewModel(
            snapshot = ActiveGameSnapshot(
                board = board,
                nextColors = listOf(BallColor.RED, BallColor.YELLOW, BallColor.BLUE),
                score = 0,
                prevBestBeforeRun = 0,
                isGameOver = false,
            ),
            bestScore = 0,
        )

        setGameContent(viewModel)
        composeRule.onNodeWithTag(BoardTestTags.cell(0, 4)).performClick()
        composeRule.onNodeWithTag(BoardTestTags.cell(4, 4)).performClick()

        composeRule.waitForIdle()
        composeRule.onNodeWithTag(HudTestTags.SCORE).assertTextEquals("10")
        composeRule.onNodeWithTag(HudTestTags.BEST).assertTextEquals("10")
        composeRule.onNodeWithTag(HudTestTags.FREE).assertTextEquals("78 free")
    }

    @Test
    fun rulesDialogOpensAndDismisses() {
        val board = Board.EMPTY.withCell(GridPos(4, 4), BallColor.RED)
        val viewModel = createDeterministicViewModel(
            snapshot = ActiveGameSnapshot(
                board = board,
                nextColors = listOf(BallColor.RED, BallColor.YELLOW, BallColor.BLUE),
                score = 0,
                prevBestBeforeRun = 0,
                isGameOver = false,
            ),
            bestScore = 0,
        )

        setGameContent(viewModel)
        composeRule.onNodeWithTag(HudTestTags.BTN_RULES).performClick()
        composeRule.onNodeWithTag(RulesDialogTestTags.DIALOG).assertIsDisplayed()

        composeRule.onNodeWithTag(RulesDialogTestTags.BTN_GOT_IT).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(RulesDialogTestTags.DIALOG).assertDoesNotExist()
    }

    @Test
    fun gameOverShowsSingleActionAndHighScoreCelebrationThenResets() {
        // Fill 80 cells with a pattern guaranteed free of adjacent same-color balls: (row * 2 + col) % 7.
        val cells = mutableMapOf<GridPos, BallColor>()
        for (r in 0 until Board.SIZE) {
            for (c in 0 until Board.SIZE) {
                if (r == 8 && c == 8) continue
                cells[GridPos(r, c)] = BallColor.entries[(r * 2 + c) % BallColor.entries.size]
            }
        }
        // Moving (8, 7) -> (8, 8) leaves (8, 7) empty; spawn original (8, 7) color so no 5-line forms.
        val movedColor = cells.getValue(GridPos(8, 7))
        val viewModel = createDeterministicViewModel(
            snapshot = ActiveGameSnapshot(
                board = Board.EMPTY.withCells(cells),
                nextColors = listOf(movedColor, BallColor.RED, BallColor.BLUE),
                score = 40,
                prevBestBeforeRun = 20,
                isGameOver = false,
            ),
            bestScore = 40,
        )

        setGameContent(viewModel)
        composeRule.onNodeWithTag(BoardTestTags.cell(8, 7)).performClick()
        composeRule.onNodeWithTag(BoardTestTags.cell(8, 8)).performClick()

        composeRule.waitForIdle()
        composeRule.onNodeWithTag(GameOverDialogTestTags.DIALOG).assertIsDisplayed()
        composeRule.onNodeWithText("Congratulations!").assertIsDisplayed()
        composeRule.onNodeWithTag(GameOverDialogTestTags.BTN_NEW_GAME).assertIsDisplayed()

        composeRule.onNodeWithTag(GameOverDialogTestTags.BTN_NEW_GAME).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(GameOverDialogTestTags.DIALOG).assertDoesNotExist()
        composeRule.onNodeWithTag(HudTestTags.SCORE).assertTextEquals("0")
    }

    @Test
    fun ctrlMAndCtrlNWorkAcrossScreenAndRulesDialogWhileBareKeysIgnored() {
        val board = Board.EMPTY.withCell(GridPos(4, 4), BallColor.GREEN)
        val viewModel = createDeterministicViewModel(
            snapshot = ActiveGameSnapshot(
                board = board,
                nextColors = listOf(BallColor.RED, BallColor.YELLOW, BallColor.BLUE),
                score = 42,
                prevBestBeforeRun = 42,
                isGameOver = false,
            ),
            bestScore = 42,
            isMuted = false,
        )

        setGameContent(viewModel)
        composeRule.onNodeWithTag(HudTestTags.SCORE).assertTextEquals("42")
        composeRule.onNodeWithTag(HudTestTags.BTN_MUTE)
            .assertContentDescriptionEquals("Mute sound and haptics")

        // Bare R and M must not trigger restart or mute.
        composeRule.onNodeWithTag(BoardTestTags.BOARD_SURFACE).performKeyInput {
            pressKey(Key.R)
            pressKey(Key.M)
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(HudTestTags.SCORE).assertTextEquals("42")
        composeRule.onNodeWithTag(HudTestTags.BTN_MUTE)
            .assertContentDescriptionEquals("Mute sound and haptics")

        // Ctrl+M toggles mute.
        composeRule.onNodeWithTag(BoardTestTags.BOARD_SURFACE).performKeyInput {
            withKeyDown(Key.CtrlLeft) {
                pressKey(Key.M)
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(HudTestTags.BTN_MUTE)
            .assertContentDescriptionEquals("Unmute sound and haptics")

        // Open Rules dialog and press Ctrl+N inside the dialog window: closes Rules and starts a new game.
        composeRule.onNodeWithTag(HudTestTags.BTN_RULES).performClick()
        composeRule.onNodeWithTag(RulesDialogTestTags.DIALOG).assertIsDisplayed()
        composeRule.onNodeWithTag(RulesDialogTestTags.BTN_GOT_IT).performKeyInput {
            withKeyDown(Key.CtrlLeft) {
                pressKey(Key.N)
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(RulesDialogTestTags.DIALOG).assertDoesNotExist()
        composeRule.onNodeWithTag(HudTestTags.SCORE).assertTextEquals("0")
    }

    private fun setGameContent(viewModel: GameViewModel) {
        composeRule.setContent {
            ColorLinezTheme(darkTheme = false) {
                GameScreen(viewModel = viewModel)
            }
        }
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule
                .onAllNodesWithTag(BoardTestTags.BOARD_SURFACE)
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
    }

    private fun createDeterministicViewModel(
        snapshot: ActiveGameSnapshot,
        bestScore: Int,
        isMuted: Boolean = false,
    ): GameViewModel = GameViewModel(
        storage = FakeUiGameStorage(
            LoadedGameState(
                activeGame = snapshot,
                bestScore = bestScore,
                isMuted = isMuted,
            ),
        ),
        soundPlayer = NoOpSoundEffectsPlayer,
        random = Random(42),
        timings = AnimationTimings.Instant,
    )
}

private class FakeUiGameStorage(
    private var state: LoadedGameState,
) : GameStorage {
    override suspend fun load(): LoadedGameState = state

    override suspend fun saveActiveGame(snapshot: ActiveGameSnapshot, bestScore: Int) {
        state = state.copy(activeGame = snapshot, bestScore = bestScore)
    }

    override suspend fun saveMuted(isMuted: Boolean) {
        state = state.copy(isMuted = isMuted)
    }
}
