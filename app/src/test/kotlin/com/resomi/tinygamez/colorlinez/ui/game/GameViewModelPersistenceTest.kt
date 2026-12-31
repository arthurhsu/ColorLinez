package com.resomi.tinygamez.colorlinez.ui.game

import com.resomi.tinygamez.colorlinez.data.ActiveGameSnapshot
import com.resomi.tinygamez.colorlinez.data.GameStorage
import com.resomi.tinygamez.colorlinez.data.LoadedGameState
import com.resomi.tinygamez.colorlinez.domain.BallColor
import com.resomi.tinygamez.colorlinez.domain.Board
import com.resomi.tinygamez.colorlinez.domain.GameEngine
import com.resomi.tinygamez.colorlinez.domain.GridPos
import java.io.IOException
import kotlin.random.Random
import kotlinx.coroutines.CompletableDeferred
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GameViewModelPersistenceTest {
    private val testDispatcher = StandardTestDispatcher()

    private class FakeGameStorage(
        private var initialLoaded: LoadedGameState = LoadedGameState(null, 0, false),
        private val loadGate: CompletableDeferred<Unit>? = null,
        private val throwOnSave: Boolean = false,
        private val firstSaveGate: CompletableDeferred<Unit>? = null,
    ) : GameStorage {
        val savedSnapshots = mutableListOf<Pair<ActiveGameSnapshot, Int>>()
        val savedMuteStates = mutableListOf<Boolean>()
        private var gatedOnce = false

        override suspend fun load(): LoadedGameState {
            loadGate?.await()
            return initialLoaded
        }

        override suspend fun saveActiveGame(snapshot: ActiveGameSnapshot, bestScore: Int) {
            if (firstSaveGate != null && !gatedOnce) {
                gatedOnce = true
                firstSaveGate.await()
            }
            if (throwOnSave) throw IOException("Disk full")
            savedSnapshots.add(snapshot to bestScore)
        }

        override suspend fun saveMuted(isMuted: Boolean) {
            if (throwOnSave) throw IOException("Disk full")
            savedMuteStates.add(isMuted)
        }
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun init_gatesUserActionsUntilAsyncLoadCompletes() = runTest(testDispatcher) {
        val gate = CompletableDeferred<Unit>()
        val savedBoard = Board.EMPTY.withCell(GridPos(2, 2), BallColor.CYAN)
        val snapshot = ActiveGameSnapshot(
            board = savedBoard,
            nextColors = listOf(BallColor.RED, BallColor.GREEN, BallColor.BLUE),
            score = 28,
            prevBestBeforeRun = 20,
            isGameOver = false,
        )
        val storage = FakeGameStorage(
            initialLoaded = LoadedGameState(snapshot, bestScore = 28, isMuted = true),
            loadGate = gate,
        )
        val vm = GameViewModel(
            storage = storage,
            random = Random(1),
            timings = AnimationTimings.Instant,
        )

        assertFalse(vm.uiState.value.isLoaded)
        vm.startNewGame()
        vm.toggleMute()
        vm.onCellActivated(GridPos(2, 2))
        assertTrue(storage.savedSnapshots.isEmpty())
        assertTrue(storage.savedMuteStates.isEmpty())

        gate.complete(Unit)
        advanceUntilIdle()

        val state = vm.uiState.value
        assertTrue(state.isLoaded)
        assertEquals(savedBoard, state.board)
        assertEquals(28, state.score)
        assertEquals(28, state.bestScore)
        assertTrue(state.isMuted)
    }

    @Test
    fun init_resumesSavedGameOverWithGameOverStatus() = runTest(testDispatcher) {
        val fullBoard = Board(List(Board.CELL_COUNT) { BallColor.entries[it % BallColor.entries.size] })
        val snapshot = ActiveGameSnapshot(
            board = fullBoard,
            nextColors = listOf(BallColor.RED, BallColor.YELLOW, BallColor.BLUE),
            score = 150,
            prevBestBeforeRun = 100,
            isGameOver = true,
        )
        val storage = FakeGameStorage(
            initialLoaded = LoadedGameState(snapshot, bestScore = 150, isMuted = false),
        )
        val vm = GameViewModel(storage = storage, random = Random(2), timings = AnimationTimings.Instant)
        advanceUntilIdle()

        assertTrue(vm.uiState.value.isGameOver)
        assertEquals(GameUiState.STATUS_GAME_OVER, vm.uiState.value.statusMessage)
        assertTrue(vm.uiState.value.isNewBest)
    }

    @Test
    fun toggleMute_persistsEvenDuringGameOver() = runTest(testDispatcher) {
        val fullBoard = Board(List(Board.CELL_COUNT) { BallColor.entries[it % BallColor.entries.size] })
        val snapshot = ActiveGameSnapshot(
            board = fullBoard,
            nextColors = listOf(BallColor.RED, BallColor.YELLOW, BallColor.BLUE),
            score = 50,
            prevBestBeforeRun = 100,
            isGameOver = true,
        )
        val storage = FakeGameStorage(
            initialLoaded = LoadedGameState(snapshot, bestScore = 100, isMuted = false),
        )
        val vm = GameViewModel(storage = storage, random = Random(3), timings = AnimationTimings.Instant)
        advanceUntilIdle()

        vm.toggleMute()
        advanceUntilIdle()

        assertTrue(vm.uiState.value.isMuted)
        assertEquals(listOf(true), storage.savedMuteStates)
    }

    @Test
    fun moveAndClear_persistsAuthoritativeSettledState() = runTest(testDispatcher) {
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
        val storage = FakeGameStorage()
        val vm = GameViewModel(
            engine = GameEngine,
            storage = storage,
            random = Random(4),
            timings = AnimationTimings.Instant,
            initialStateOverride = GameUiState(board = board, bestScore = 10, prevBestBeforeRun = 10, isLoaded = true),
        )

        vm.onCellActivated(GridPos(1, 3))
        vm.onCellActivated(GridPos(4, 3))
        advanceUntilIdle()

        assertEquals(1, storage.savedSnapshots.size)
        val (savedSnapshot, savedBest) = storage.savedSnapshots.single()
        assertEquals(18, savedSnapshot.score)
        assertEquals(18, savedBest)
        assertEquals(1, savedSnapshot.board.ballCount)
    }

    @Test
    fun storageIOException_doesNotCrashGameplayOrMuteToggle() = runTest(testDispatcher) {
        val storage = FakeGameStorage(throwOnSave = true)
        val vm = GameViewModel(
            storage = storage,
            random = Random(5),
            timings = AnimationTimings.Instant,
        )
        advanceUntilIdle()

        assertTrue(vm.uiState.value.isLoaded)
        vm.toggleMute()
        vm.startNewGame()
        advanceUntilIdle()

        assertTrue(vm.uiState.value.isMuted)
        assertEquals(5, vm.uiState.value.board.ballCount)
    }

    @Test
    fun startNewGame_dropsStaleQueuedTurnSaveBehindMutex() = runTest(testDispatcher) {
        val saveGate = CompletableDeferred<Unit>()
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
        val storage = FakeGameStorage(firstSaveGate = saveGate)
        val vm = GameViewModel(
            engine = GameEngine,
            storage = storage,
            random = Random(6),
            timings = AnimationTimings.Default,
            initialStateOverride = GameUiState(board = board, isLoaded = true),
        )

        // First call starts a new game whose save holds saveMutex on saveGate; then execute a
        // fast move that queues a turn save behind the mutex, and immediately reset again so
        // the queued turn save has a stale sessionId when it finally acquires saveMutex.
        vm.startNewGame()
        val firstBall = vm.uiState.value.board.cells.indexOfFirst { it != null }
        val firstEmpty = vm.uiState.value.board.cells.indexOfFirst { it == null }
        vm.onCellActivated(GridPos.fromIndex(firstBall))
        vm.onCellActivated(GridPos.fromIndex(firstEmpty))
        advanceTimeBy(400L) // Past hop + pre-spawn pause so turn save is queued behind saveGate
        vm.startNewGame()

        saveGate.complete(Unit)
        advanceUntilIdle()

        // First (blocked) save + final reset save ran; stale intermediate turn save was dropped.
        assertEquals(2, storage.savedSnapshots.size)
        assertEquals(vm.uiState.value.board, storage.savedSnapshots.last().first.board)
        assertEquals(0, storage.savedSnapshots.last().first.score)
    }

    @Test
    fun nonClearingMove_persistsSettledPostSpawnBoardBeforeSpawnAnimationFinishes() =
        runTest(testDispatcher) {
            val start = GridPos(0, 0)
            val target = GridPos(0, 1)
            val board = Board.EMPTY.withCell(start, BallColor.RED)
            val storage = FakeGameStorage()
            val vm = GameViewModel(
                engine = GameEngine,
                storage = storage,
                random = Random(8),
                timings = AnimationTimings.Default,
                initialStateOverride = GameUiState(
                    board = board,
                    nextColors = listOf(BallColor.BLUE, BallColor.GREEN, BallColor.YELLOW),
                    isLoaded = true,
                ),
            )

            vm.onCellActivated(start)
            vm.onCellActivated(target)
            // 1-step hop = 58ms + preSpawnPause = 80ms -> at 150ms spawn animation (270ms) is
            // still running, yet the settled 4-ball post-spawn state is already persisted.
            advanceTimeBy(150L)

            assertTrue(vm.uiState.value.isAnimating)
            assertEquals(1, storage.savedSnapshots.size)
            assertEquals(4, storage.savedSnapshots.single().first.board.ballCount)

            advanceUntilIdle()
            assertFalse(vm.uiState.value.isAnimating)
        }
}
