package com.resomi.tinygamez.colorlinez.ui.game

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resomi.tinygamez.colorlinez.audio.NoOpSoundEffectsPlayer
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
import com.resomi.tinygamez.colorlinez.domain.LineClearGroup
import java.io.IOException
import kotlin.random.Random
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Orchestrates ColorLinez player turns, stepped animations, persistence, feedback, and resets. */
class GameViewModel internal constructor(
    private val engine: GameEngine,
    private val storage: GameStorage,
    private val soundPlayer: SoundEffectsPlayer = NoOpSoundEffectsPlayer,
    private val random: Random,
    private val timings: AnimationTimings,
    initialStateOverride: GameUiState?,
) : ViewModel() {
    constructor(
        engine: GameEngine = GameEngine,
        storage: GameStorage = NoOpGameStorage,
        soundPlayer: SoundEffectsPlayer = NoOpSoundEffectsPlayer,
        random: Random = Random.Default,
        timings: AnimationTimings = AnimationTimings.Default,
    ) : this(
        engine = engine,
        storage = storage,
        soundPlayer = soundPlayer,
        random = random,
        timings = timings,
        initialStateOverride = null,
    )

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private val _hapticCues = MutableSharedFlow<HapticCue>(
        extraBufferCapacity = 8,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val hapticCues: SharedFlow<HapticCue> = _hapticCues.asSharedFlow()

    private val saveMutex = Mutex()
    private var highWaterBestScore: Int = 0
    private var sessionId: Long = 0L
    private var nextFloatId: Long = 0L
    private var nextConfettiId: Long = 0L
    private var turnJob: Job? = null
    private var spawnClearJob: Job? = null
    private var shakeJob: Job? = null
    private var floatScoreJob: Job? = null

    init {
        if (initialStateOverride != null) {
            highWaterBestScore = initialStateOverride.bestScore
            soundPlayer.setMuted(initialStateOverride.isMuted)
            _uiState.value = initialStateOverride
        } else {
            viewModelScope.launch {
                loadInitialState()
            }
        }
    }

    fun onCellActivated(pos: GridPos) {
        val current = _uiState.value
        if (!current.isLoaded || current.isAnimating || current.isGameOver) return

        val tappedBall = current.board[pos]
        if (tappedBall != null) {
            if (current.selectedPos == pos) {
                _uiState.update {
                    it.copy(
                        selectedPos = null,
                        statusMessage = GameUiState.STATUS_SELECT_BALL,
                    )
                }
            } else {
                soundPlayer.play(SoundCue.SELECT)
                emitHaptic(HapticCue.SELECT)
                _uiState.update {
                    it.copy(
                        selectedPos = pos,
                        statusMessage = GameUiState.STATUS_TAP_EMPTY_CELL,
                    )
                }
            }
            return
        }

        val selected = current.selectedPos
        if (selected == null) {
            _uiState.update { it.copy(statusMessage = GameUiState.STATUS_SELECT_BALL_FIRST) }
            return
        }

        val moveResult = engine.applyPlayerMove(
            board = current.board,
            from = selected,
            to = pos,
            nextColors = current.nextColors,
            random = random,
        )
        if (moveResult == null) {
            triggerBlockedShake(pos)
            return
        }

        // Guard synchronously on Main before launching coroutine to block same-frame rapid taps.
        val activeSession = sessionId
        val movingColor = current.board[selected] ?: return
        spawnClearJob?.cancel()
        spawnClearJob = null
        shakeJob?.cancel()
        shakeJob = null
        _uiState.update {
            it.copy(
                selectedPos = null,
                isAnimating = true,
                spawningPositions = emptySet(),
                shakingPos = null,
            )
        }

        turnJob = viewModelScope.launch {
            var animatedBoard = current.board
            var prevPos: GridPos = selected
            val stepDelay = timings.hopStepMs(moveResult.path.size)
            for (step in moveResult.path) {
                if (activeSession != sessionId) return@launch
                animatedBoard = animatedBoard.withCells(mapOf(prevPos to null, step to movingColor))
                prevPos = step
                soundPlayer.play(SoundCue.HOP)
                _uiState.update { it.copy(board = animatedBoard) }
                if (stepDelay > 0L) delay(stepDelay)
            }
            if (activeSession != sessionId) return@launch

            if (moveResult.didClear) {
                val finalNextColors = moveResult.nextColorsAfterRefill ?: current.nextColors
                val postClearScore = current.score + moveResult.totalPoints
                val postClearBest = maxOf(current.bestScore, postClearScore)
                enqueueSaveActiveGame(
                    snapshot = ActiveGameSnapshot(
                        board = moveResult.boardAfterRefill,
                        nextColors = finalNextColors,
                        score = postClearScore,
                        prevBestBeforeRun = current.prevBestBeforeRun,
                        isGameOver = false,
                    ),
                    bestScore = postClearBest,
                    expectedSession = activeSession,
                )

                animateLineClear(
                    groups = moveResult.clearGroups,
                    totalPoints = moveResult.totalPoints,
                    boardAfterClear = moveResult.boardAfterClear,
                    isLucky = false,
                    activeSession = activeSession,
                )
                if (activeSession != sessionId) return@launch

                if (moveResult.emptyBoardRefillPositions.isNotEmpty()) {
                    animateRefill(
                        boardAfterRefill = moveResult.boardAfterRefill,
                        refillPositions = moveResult.emptyBoardRefillPositions,
                        nextColorsAfterRefill = finalNextColors,
                        activeSession = activeSession,
                    )
                    if (activeSession != sessionId) return@launch
                }

                _uiState.update {
                    it.copy(
                        statusMessage =
                            "Cleared ${moveResult.clearedPositions.size} (+${moveResult.totalPoints})! Extra turn",
                        isAnimating = false,
                    )
                }
                return@launch
            }

            // Computer turn: place next 3 balls and resolve any lucky clears.
            if (timings.preSpawnPauseMs > 0L) delay(timings.preSpawnPauseMs)
            if (activeSession != sessionId) return@launch

            val spawnResult = engine.applyComputerSpawn(
                board = moveResult.boardAfterMove,
                incomingColors = _uiState.value.nextColors,
                random = random,
            )
            val settledScore = current.score + spawnResult.totalLuckyPoints
            val settledBest = maxOf(current.bestScore, settledScore)
            enqueueSaveActiveGame(
                snapshot = ActiveGameSnapshot(
                    board = spawnResult.finalBoard,
                    nextColors = spawnResult.finalNextColors,
                    score = settledScore,
                    prevBestBeforeRun = current.prevBestBeforeRun,
                    isGameOver = spawnResult.isGameOver,
                ),
                bestScore = settledBest,
                expectedSession = activeSession,
            )

            soundPlayer.play(SoundCue.SPAWN)
            _uiState.update {
                it.copy(
                    board = spawnResult.boardAfterSpawn,
                    spawningPositions = spawnResult.spawnedPositions,
                    nextColors = spawnResult.nextColors,
                )
            }
            if (timings.spawnMs > 0L) delay(timings.spawnMs)
            if (activeSession != sessionId) return@launch
            _uiState.update { it.copy(spawningPositions = emptySet()) }

            if (spawnResult.didLuckyClear) {
                animateLineClear(
                    groups = spawnResult.luckyClearGroups,
                    totalPoints = spawnResult.totalLuckyPoints,
                    boardAfterClear = spawnResult.boardAfterLuckyClears,
                    isLucky = true,
                    activeSession = activeSession,
                )
                if (activeSession != sessionId) return@launch

                if (spawnResult.emptyBoardRefillPositions.isNotEmpty()) {
                    animateRefill(
                        boardAfterRefill = spawnResult.finalBoard,
                        refillPositions = spawnResult.emptyBoardRefillPositions,
                        nextColorsAfterRefill = spawnResult.finalNextColors,
                        activeSession = activeSession,
                    )
                    if (activeSession != sessionId) return@launch
                }
            }

            val finalStatus = when {
                spawnResult.isGameOver -> GameUiState.STATUS_GAME_OVER
                spawnResult.didLuckyClear -> "Lucky clear (+${spawnResult.totalLuckyPoints})! Your turn"
                else -> GameUiState.STATUS_SELECT_BALL
            }
            val celebrateHighScore =
                spawnResult.isGameOver && settledScore > 0 && settledScore > current.prevBestBeforeRun
            val confettiId = if (celebrateHighScore) ++nextConfettiId else null
            _uiState.update {
                it.copy(
                    board = spawnResult.finalBoard,
                    nextColors = spawnResult.finalNextColors,
                    isGameOver = spawnResult.isGameOver,
                    confettiEventId = confettiId,
                    statusMessage = finalStatus,
                    isAnimating = false,
                )
            }
            if (celebrateHighScore) {
                soundPlayer.play(SoundCue.HIGH_SCORE_FANFARE)
                emitHaptic(HapticCue.HIGH_SCORE)
            }
        }
    }

    fun clearSelection() {
        val current = _uiState.value
        if (current.isAnimating || current.selectedPos == null) return
        _uiState.update {
            it.copy(
                selectedPos = null,
                statusMessage = GameUiState.STATUS_SELECT_BALL,
            )
        }
    }

    fun toggleMute() {
        val current = _uiState.value
        if (!current.isLoaded) return
        val newMuted = !current.isMuted
        soundPlayer.setMuted(newMuted)
        _uiState.update { it.copy(isMuted = newMuted) }
        viewModelScope.launch {
            saveMutex.withLock {
                try {
                    storage.saveMuted(_uiState.value.isMuted)
                } catch (_: IOException) {
                    // Best-effort persistence; keep gameplay uninterrupted.
                }
            }
        }
    }

    fun onConfettiConsumed(eventId: Long) {
        _uiState.update { state ->
            if (state.confettiEventId == eventId) state.copy(confettiEventId = null) else state
        }
    }

    /** Stops in-flight audio (such as high-score fanfare) when backgrounded without releasing. */
    fun onAppBackgrounded() {
        soundPlayer.cancelAll()
    }

    fun startNewGame() {
        val current = _uiState.value
        if (!current.isLoaded) return
        startFreshGameInternal(
            preservedBest = maxOf(current.bestScore, highWaterBestScore),
            preservedMuted = current.isMuted,
        )
    }

    override fun onCleared() {
        super.onCleared()
        soundPlayer.release()
    }

    private suspend fun loadInitialState() {
        val loaded = try {
            storage.load()
        } catch (_: IOException) {
            LoadedGameState(activeGame = null, bestScore = 0, isMuted = false)
        }
        highWaterBestScore = maxOf(highWaterBestScore, loaded.bestScore)
        soundPlayer.setMuted(loaded.isMuted)
        val saved = loaded.activeGame
        if (saved != null) {
            _uiState.value = GameUiState(
                board = saved.board,
                nextColors = saved.nextColors,
                score = saved.score,
                bestScore = loaded.bestScore,
                prevBestBeforeRun = saved.prevBestBeforeRun,
                statusMessage = if (saved.isGameOver) {
                    GameUiState.STATUS_GAME_OVER
                } else {
                    GameUiState.STATUS_SELECT_BALL
                },
                isGameOver = saved.isGameOver,
                confettiEventId = null,
                isMuted = loaded.isMuted,
                isLoaded = true,
            )
        } else {
            startFreshGameInternal(
                preservedBest = loaded.bestScore,
                preservedMuted = loaded.isMuted,
            )
        }
    }

    private fun startFreshGameInternal(
        preservedBest: Int,
        preservedMuted: Boolean,
    ) {
        sessionId++
        cancelTransientJobs()
        soundPlayer.cancelAll()

        val activeSession = sessionId
        val initial = engine.createInitialState(random)

        _uiState.value = GameUiState(
            board = initial.board,
            nextColors = initial.nextColors,
            score = 0,
            bestScore = preservedBest,
            prevBestBeforeRun = preservedBest,
            selectedPos = null,
            spawningPositions = initial.spawnedPositions,
            clearingPositions = emptySet(),
            shakingPos = null,
            floatingScore = null,
            statusMessage = GameUiState.STATUS_SELECT_BALL,
            isAnimating = false,
            isGameOver = false,
            confettiEventId = null,
            isMuted = preservedMuted,
            isLoaded = true,
        )

        enqueueSaveActiveGame(
            snapshot = ActiveGameSnapshot(
                board = initial.board,
                nextColors = initial.nextColors,
                score = 0,
                prevBestBeforeRun = preservedBest,
                isGameOver = false,
            ),
            bestScore = preservedBest,
            expectedSession = activeSession,
        )

        if (timings.spawnMs > 0L) {
            spawnClearJob = viewModelScope.launch {
                delay(timings.spawnMs)
                if (activeSession != sessionId) return@launch
                _uiState.update { it.copy(spawningPositions = emptySet()) }
            }
        } else {
            _uiState.update { it.copy(spawningPositions = emptySet()) }
        }
    }

    private fun enqueueSaveActiveGame(
        snapshot: ActiveGameSnapshot,
        bestScore: Int,
        expectedSession: Long,
    ) {
        highWaterBestScore = maxOf(highWaterBestScore, bestScore, snapshot.score)
        viewModelScope.launch {
            saveMutex.withLock {
                if (expectedSession != sessionId) return@withLock
                try {
                    storage.saveActiveGame(snapshot, bestScore)
                } catch (_: IOException) {
                    // Best-effort auto-save; never crash active gameplay on disk failure.
                }
            }
        }
    }

    private suspend fun animateLineClear(
        groups: List<LineClearGroup>,
        totalPoints: Int,
        boardAfterClear: Board,
        isLucky: Boolean,
        activeSession: Long,
    ) {
        val clearedSet = groups.flatMapTo(LinkedHashSet()) { it.positions }
        val anchor = groups.first().anchorPos
        val suffix = if (isLucky) " Lucky!" else ""
        val popup = FloatingScore(
            pos = anchor,
            text = "+$totalPoints$suffix",
            id = ++nextFloatId,
        )

        soundPlayer.playClear(clearedSet.size)
        emitHaptic(HapticCue.CLEAR)

        _uiState.update { state ->
            val newScore = state.score + totalPoints
            val newBest = maxOf(state.bestScore, newScore)
            state.copy(
                score = newScore,
                bestScore = newBest,
                clearingPositions = clearedSet,
                floatingScore = popup,
            )
        }
        scheduleClearFloatingScore(popup.id, activeSession)

        if (timings.clearMs > 0L) delay(timings.clearMs)
        if (activeSession != sessionId) return

        _uiState.update {
            it.copy(
                board = boardAfterClear,
                clearingPositions = emptySet(),
            )
        }
    }

    private suspend fun animateRefill(
        boardAfterRefill: Board,
        refillPositions: Set<GridPos>,
        nextColorsAfterRefill: List<BallColor>,
        activeSession: Long,
    ) {
        soundPlayer.play(SoundCue.SPAWN)
        _uiState.update {
            it.copy(
                board = boardAfterRefill,
                spawningPositions = refillPositions,
                nextColors = nextColorsAfterRefill,
            )
        }
        if (timings.spawnMs > 0L) delay(timings.spawnMs)
        if (activeSession != sessionId) return
        _uiState.update { it.copy(spawningPositions = emptySet()) }
    }

    private fun triggerBlockedShake(pos: GridPos) {
        val activeSession = sessionId
        shakeJob?.cancel()
        soundPlayer.play(SoundCue.BLOCKED)
        emitHaptic(HapticCue.BLOCKED)
        _uiState.update {
            it.copy(
                shakingPos = pos,
                statusMessage = GameUiState.STATUS_PATH_BLOCKED,
            )
        }
        if (timings.shakeMs > 0L) {
            shakeJob = viewModelScope.launch {
                delay(timings.shakeMs)
                if (activeSession != sessionId) return@launch
                _uiState.update { it.copy(shakingPos = null) }
            }
        } else {
            _uiState.update { it.copy(shakingPos = null) }
        }
    }

    private fun scheduleClearFloatingScore(popupId: Long, activeSession: Long) {
        floatScoreJob?.cancel()
        if (timings.floatScoreMs > 0L) {
            floatScoreJob = viewModelScope.launch {
                delay(timings.floatScoreMs)
                if (activeSession != sessionId) return@launch
                _uiState.update { state ->
                    if (state.floatingScore?.id == popupId) state.copy(floatingScore = null) else state
                }
            }
        }
    }

    private fun emitHaptic(cue: HapticCue) {
        if (!_uiState.value.isMuted) {
            _hapticCues.tryEmit(cue)
        }
    }

    private fun cancelTransientJobs() {
        turnJob?.cancel()
        turnJob = null
        spawnClearJob?.cancel()
        spawnClearJob = null
        shakeJob?.cancel()
        shakeJob = null
        floatScoreJob?.cancel()
        floatScoreJob = null
    }
}
