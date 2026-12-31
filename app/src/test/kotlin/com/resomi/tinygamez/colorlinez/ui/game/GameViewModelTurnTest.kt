package com.resomi.tinygamez.colorlinez.ui.game

import com.resomi.tinygamez.colorlinez.data.NoOpGameStorage
import com.resomi.tinygamez.colorlinez.domain.BallColor
import com.resomi.tinygamez.colorlinez.domain.Board
import com.resomi.tinygamez.colorlinez.domain.GameEngine
import com.resomi.tinygamez.colorlinez.domain.GridPos
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GameViewModelTurnTest {
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun init_startsWithFiveBallsThreePreviewsAndLoadedState() = runTest(testDispatcher) {
        val vm = GameViewModel(random = Random(42), timings = AnimationTimings.Instant)
        advanceUntilIdle()
        val state = vm.uiState.value

        assertTrue(state.isLoaded)
        assertEquals(5, state.board.ballCount)
        assertEquals(3, state.nextColors.size)
        assertFalse(state.isGameOver)
        assertFalse(state.isAnimating)
    }

    @Test
    fun onCellActivated_togglesSelectionAndShowsBlockedStatus() = runTest(testDispatcher) {
        val start = GridPos(0, 0)
        val blocked = GridPos(1, 1)
        val board = Board.EMPTY.withCells(
            mapOf(
                start to BallColor.RED,
                GridPos(0, 1) to BallColor.BLUE,
                GridPos(1, 0) to BallColor.BLUE,
            ),
        )
        val vm = GameViewModel(
            engine = GameEngine,
            storage = NoOpGameStorage,
            random = Random(1),
            timings = AnimationTimings.Default,
            initialStateOverride = GameUiState(board = board, isLoaded = true),
        )

        vm.onCellActivated(start)
        assertEquals(start, vm.uiState.value.selectedPos)

        vm.onCellActivated(blocked)
        assertEquals(blocked, vm.uiState.value.shakingPos)
        assertEquals(GameUiState.STATUS_PATH_BLOCKED, vm.uiState.value.statusMessage)
        advanceUntilIdle()
        assertNull(vm.uiState.value.shakingPos)

        vm.onCellActivated(start)
        assertNull(vm.uiState.value.selectedPos)
    }

    @Test
    fun onCellActivated_nonClearingMoveTriggersComputerThreeBallSpawn() = runTest(testDispatcher) {
        val start = GridPos(0, 0)
        val target = GridPos(0, 2)
        val board = Board.EMPTY.withCell(start, BallColor.GREEN)
        val vm = GameViewModel(
            engine = GameEngine,
            storage = NoOpGameStorage,
            random = Random(7),
            timings = AnimationTimings.Instant,
            initialStateOverride = GameUiState(
                board = board,
                nextColors = listOf(BallColor.RED, BallColor.YELLOW, BallColor.BLUE),
                isLoaded = true,
            ),
        )

        vm.onCellActivated(start)
        vm.onCellActivated(target)
        advanceUntilIdle()

        val after = vm.uiState.value
        assertEquals(BallColor.GREEN, after.board[target])
        assertEquals(4, after.board.ballCount)
        assertFalse(after.isAnimating)
        assertFalse(after.isGameOver)
    }

    @Test
    fun onCellActivated_playerLineClearScoresAndGrantsExtraTurnWithoutSpawn() = runTest(testDispatcher) {
        val board = Board.EMPTY.withCells(
            mapOf(
                GridPos(4, 1) to BallColor.CYAN,
                GridPos(4, 2) to BallColor.CYAN,
                GridPos(4, 4) to BallColor.CYAN,
                GridPos(4, 5) to BallColor.CYAN,
                GridPos(4, 6) to BallColor.CYAN,
                GridPos(1, 3) to BallColor.CYAN,
                GridPos(0, 0) to BallColor.BROWN,
            ),
        )
        val vm = GameViewModel(
            engine = GameEngine,
            storage = NoOpGameStorage,
            random = Random(3),
            timings = AnimationTimings.Instant,
            initialStateOverride = GameUiState(board = board, isLoaded = true),
        )

        vm.onCellActivated(GridPos(1, 3))
        vm.onCellActivated(GridPos(4, 3))
        advanceUntilIdle()

        val after = vm.uiState.value
        assertEquals(18, after.score)
        assertEquals(18, after.bestScore)
        assertTrue(after.isNewBest)
        assertEquals(1, after.board.ballCount)
        assertNotNull(after.floatingScore)
        assertEquals("+18", after.floatingScore?.text)
        assertFalse(after.isAnimating)
    }

    @Test
    fun onCellActivated_clearingLastBallsRefillsBoard() = runTest(testDispatcher) {
        val board = Board.EMPTY.withCells(
            mapOf(
                GridPos(4, 0) to BallColor.MAGENTA,
                GridPos(4, 1) to BallColor.MAGENTA,
                GridPos(4, 2) to BallColor.MAGENTA,
                GridPos(4, 3) to BallColor.MAGENTA,
                GridPos(2, 4) to BallColor.MAGENTA,
            ),
        )
        val vm = GameViewModel(
            engine = GameEngine,
            storage = NoOpGameStorage,
            random = Random(9),
            timings = AnimationTimings.Instant,
            initialStateOverride = GameUiState(board = board, isLoaded = true),
        )

        vm.onCellActivated(GridPos(2, 4))
        vm.onCellActivated(GridPos(4, 4))
        advanceUntilIdle()

        assertEquals(10, vm.uiState.value.score)
        assertEquals(3, vm.uiState.value.board.ballCount)
    }

    @Test
    fun startNewGame_cancelsMidAnimationTurnAndPreservesBestScore() = runTest(testDispatcher) {
        val start = GridPos(0, 0)
        val target = GridPos(0, 8)
        val board = Board.EMPTY.withCell(start, BallColor.RED)
        val vm = GameViewModel(
            engine = GameEngine,
            storage = NoOpGameStorage,
            random = Random(15),
            timings = AnimationTimings.Default,
            initialStateOverride = GameUiState(
                board = board,
                score = 40,
                bestScore = 100,
                isLoaded = true,
            ),
        )

        vm.onCellActivated(start)
        vm.onCellActivated(target)
        assertTrue(vm.uiState.value.isAnimating)
        advanceTimeBy(60L)

        vm.startNewGame()
        advanceUntilIdle()

        val afterReset = vm.uiState.value
        assertFalse(afterReset.isAnimating)
        assertEquals(0, afterReset.score)
        assertEquals(100, afterReset.bestScore)
        assertEquals(100, afterReset.prevBestBeforeRun)
        assertEquals(5, afterReset.board.ballCount)
    }
}
