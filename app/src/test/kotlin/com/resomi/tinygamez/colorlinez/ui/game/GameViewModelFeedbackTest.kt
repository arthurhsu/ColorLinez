package com.resomi.tinygamez.colorlinez.ui.game

import com.resomi.tinygamez.colorlinez.audio.SoundCue
import com.resomi.tinygamez.colorlinez.audio.SoundEffectsPlayer
import com.resomi.tinygamez.colorlinez.data.ActiveGameSnapshot
import com.resomi.tinygamez.colorlinez.data.GameStorage
import com.resomi.tinygamez.colorlinez.data.LoadedGameState
import com.resomi.tinygamez.colorlinez.data.NoOpGameStorage
import com.resomi.tinygamez.colorlinez.domain.BallColor
import com.resomi.tinygamez.colorlinez.domain.Board
import com.resomi.tinygamez.colorlinez.domain.GameEngine
import com.resomi.tinygamez.colorlinez.domain.GridPos
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GameViewModelFeedbackTest {
    private val testDispatcher = StandardTestDispatcher()

    private class RecordingSoundPlayer : SoundEffectsPlayer {
        val playedCues = mutableListOf<SoundCue>()
        val clearedCounts = mutableListOf<Int>()
        val muteUpdates = mutableListOf<Boolean>()
        var cancelCount: Int = 0
        var releaseCount: Int = 0

        override fun play(cue: SoundCue) {
            playedCues.add(cue)
        }

        override fun playClear(clearedCount: Int) {
            clearedCounts.add(clearedCount)
        }

        override fun setMuted(muted: Boolean) {
            muteUpdates.add(muted)
        }

        override fun cancelAll() {
            cancelCount++
        }

        override fun release() {
            releaseCount++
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
    fun selectHopAndClear_emitExpectedSoundAndHapticCues() = runTest(testDispatcher) {
        val sound = RecordingSoundPlayer()
        val board = Board.EMPTY.withCells(
            mapOf(
                GridPos(4, 1) to BallColor.CYAN,
                GridPos(4, 2) to BallColor.CYAN,
                GridPos(4, 4) to BallColor.CYAN,
                GridPos(4, 5) to BallColor.CYAN,
                GridPos(4, 6) to BallColor.CYAN,
                GridPos(3, 3) to BallColor.CYAN,
                GridPos(0, 0) to BallColor.BROWN,
            ),
        )
        val vm = GameViewModel(
            engine = GameEngine,
            storage = NoOpGameStorage,
            soundPlayer = sound,
            random = Random(1),
            timings = AnimationTimings.Instant,
            initialStateOverride = GameUiState(board = board, isLoaded = true),
        )
        val haptics = mutableListOf<HapticCue>()
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.hapticCues.collect { haptics.add(it) }
        }

        vm.onCellActivated(GridPos(3, 3))
        vm.onCellActivated(GridPos(4, 3))
        advanceUntilIdle()

        assertEquals(listOf(SoundCue.SELECT, SoundCue.HOP), sound.playedCues)
        assertEquals(listOf(6), sound.clearedCounts)
        assertEquals(listOf(HapticCue.SELECT, HapticCue.CLEAR), haptics)
        collectJob.cancel()
    }

    @Test
    fun liveHighScoreGameOver_triggersFanfareAndOneShotConfetti() = runTest(testDispatcher) {
        val sound = RecordingSoundPlayer()
        // Build a nearly full non-5-line board with 2 empty cells; moving 1 ball lets computer
        // fill the remaining 2 cells and end the game with a new best score.
        val cells = MutableList<BallColor?>(Board.CELL_COUNT) { idx ->
            val r = idx / Board.SIZE
            val c = idx % Board.SIZE
            BallColor.entries[(r * 3 + c * 2 + (r % 2)) % BallColor.entries.size]
        }
        cells[GridPos(0, 1).index] = null
        cells[GridPos(8, 8).index] = null
        val board = Board(cells)

        val vm = GameViewModel(
            engine = GameEngine,
            storage = NoOpGameStorage,
            soundPlayer = sound,
            random = Random(12),
            timings = AnimationTimings.Instant,
            initialStateOverride = GameUiState(
                board = board,
                nextColors = listOf(BallColor.BROWN, BallColor.MAGENTA, BallColor.YELLOW),
                score = 120,
                bestScore = 120,
                prevBestBeforeRun = 80,
                isLoaded = true,
            ),
        )
        val haptics = mutableListOf<HapticCue>()
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.hapticCues.collect { haptics.add(it) }
        }

        vm.onCellActivated(GridPos(0, 0))
        vm.onCellActivated(GridPos(0, 1))
        advanceUntilIdle()

        assertTrue(vm.uiState.value.isGameOver)
        val confettiId = vm.uiState.value.confettiEventId
        assertNotNull(confettiId)
        assertTrue(SoundCue.HIGH_SCORE_FANFARE in sound.playedCues)
        assertTrue(HapticCue.HIGH_SCORE in haptics)

        vm.onConfettiConsumed(confettiId!!)
        assertNull(vm.uiState.value.confettiEventId)
        collectJob.cancel()
    }

    @Test
    fun coldResumeGameOver_doesNotReplayFanfareOrConfetti() = runTest(testDispatcher) {
        val sound = RecordingSoundPlayer()
        val fullBoard = Board(List(Board.CELL_COUNT) { BallColor.entries[it % BallColor.entries.size] })
        val storage = object : GameStorage {
            override suspend fun load(): LoadedGameState = LoadedGameState(
                activeGame = ActiveGameSnapshot(
                    board = fullBoard,
                    nextColors = listOf(BallColor.RED, BallColor.BLUE, BallColor.GREEN),
                    score = 200,
                    prevBestBeforeRun = 100,
                    isGameOver = true,
                ),
                bestScore = 200,
                isMuted = true,
            )

            override suspend fun saveActiveGame(snapshot: ActiveGameSnapshot, bestScore: Int) = Unit
            override suspend fun saveMuted(isMuted: Boolean) = Unit
        }
        val vm = GameViewModel(
            storage = storage,
            soundPlayer = sound,
            random = Random(3),
            timings = AnimationTimings.Instant,
        )
        advanceUntilIdle()

        assertTrue(vm.uiState.value.isGameOver)
        assertNull(vm.uiState.value.confettiEventId)
        assertTrue(sound.playedCues.isEmpty())
        assertEquals(listOf(true), sound.muteUpdates)
    }

    @Test
    fun lifecycleHooks_stopAudioOnBackgroundAndReleaseOnCleared() = runTest(testDispatcher) {
        val sound = RecordingSoundPlayer()
        val vm = GameViewModel(
            soundPlayer = sound,
            random = Random(4),
            timings = AnimationTimings.Instant,
        )
        advanceUntilIdle()

        vm.onAppBackgrounded()
        val cancelsAfterBackground = sound.cancelCount
        assertTrue(cancelsAfterBackground >= 1)

        vm.toggleMute()
        assertEquals(true, sound.muteUpdates.last())

        val onClearedMethod = GameViewModel::class.java.getDeclaredMethod("onCleared")
        onClearedMethod.isAccessible = true
        onClearedMethod.invoke(vm)
        assertEquals(1, sound.releaseCount)
    }
}
