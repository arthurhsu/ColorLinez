package com.resomi.tinygamez.colorlinez.ui.game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.resomi.tinygamez.colorlinez.domain.BallColor
import com.resomi.tinygamez.colorlinez.domain.Board
import com.resomi.tinygamez.colorlinez.domain.GridPos
import com.resomi.tinygamez.colorlinez.ui.theme.ColorLinezTheme

/** Root stateful ColorLinez screen backed by [GameViewModel]. */
@Composable
fun GameScreen(
    viewModel: GameViewModel,
    hingeLayout: HingeLayout? = null,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    CollectGameHaptics(
        hapticCues = viewModel.hapticCues,
        isMuted = uiState.isMuted,
    )

    GameScreenContent(
        uiState = uiState,
        hingeLayout = hingeLayout,
        onCellActivated = viewModel::onCellActivated,
        onClearSelection = viewModel::clearSelection,
        onToggleMute = viewModel::toggleMute,
        onStartNewGame = viewModel::startNewGame,
        onConfettiFinished = viewModel::onConfettiConsumed,
        modifier = modifier,
    )
}

/** Stateless adaptive ColorLinez screen assembling board, HUD, and dialogs. */
@Composable
fun GameScreenContent(
    uiState: GameUiState,
    hingeLayout: HingeLayout? = null,
    onCellActivated: (GridPos) -> Unit,
    onClearSelection: () -> Unit = {},
    onToggleMute: () -> Unit,
    onStartNewGame: () -> Unit,
    onConfettiFinished: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isRulesDialogOpen by rememberSaveable { mutableStateOf(false) }
    var keyboardFocusPos by remember { mutableStateOf<GridPos?>(null) }
    val boardFocusRequester = remember { FocusRequester() }

    val handleStartNewGame: () -> Unit = {
        isRulesDialogOpen = false
        keyboardFocusPos = null
        onStartNewGame()
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .globalGameShortcuts(
                onNewGame = handleStartNewGame,
                onToggleMute = onToggleMute,
            ),
        color = MaterialTheme.colorScheme.background,
    ) {
        if (!uiState.isLoaded) {
            return@Surface
        }

        val density = LocalDensity.current
        val layoutDirection = LocalLayoutDirection.current
        val safeDrawing = WindowInsets.safeDrawing
        val insetAdjustedHinge = hingeLayout?.let { hinge ->
            val leadingInsetPx = when (hinge.orientation) {
                HingeOrientation.VERTICAL -> safeDrawing.getLeft(density, layoutDirection)
                HingeOrientation.HORIZONTAL -> safeDrawing.getTop(density)
            }
            val leadingInsetDp = with(density) { leadingInsetPx.toDp() }
            hinge.copy(startEdgeDp = (hinge.startEdgeDp - leadingInsetDp).coerceAtLeast(0.dp))
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
        ) {
            val metrics = AdaptiveLayoutMetrics.compute(
                maxWidth = maxWidth,
                maxHeight = maxHeight,
                hinge = insetAdjustedHinge,
            )

            when (metrics.mode) {
                LayoutMode.STACKED -> StackedGameLayout(
                    uiState = uiState,
                    metrics = metrics,
                    keyboardFocusPos = keyboardFocusPos,
                    boardFocusRequester = boardFocusRequester,
                    onKeyboardFocusChange = { keyboardFocusPos = it },
                    onClearSelection = onClearSelection,
                    onCellActivated = onCellActivated,
                    onToggleMute = onToggleMute,
                    onOpenRules = { isRulesDialogOpen = true },
                    onStartNewGame = handleStartNewGame,
                )

                LayoutMode.WIDE -> WideGameLayout(
                    uiState = uiState,
                    metrics = metrics,
                    availableHeight = maxHeight,
                    keyboardFocusPos = keyboardFocusPos,
                    boardFocusRequester = boardFocusRequester,
                    onKeyboardFocusChange = { keyboardFocusPos = it },
                    onClearSelection = onClearSelection,
                    onCellActivated = onCellActivated,
                    onToggleMute = onToggleMute,
                    onOpenRules = { isRulesDialogOpen = true },
                    onStartNewGame = handleStartNewGame,
                )

                LayoutMode.BOOK_HINGE -> BookHingeGameLayout(
                    uiState = uiState,
                    metrics = metrics,
                    keyboardFocusPos = keyboardFocusPos,
                    boardFocusRequester = boardFocusRequester,
                    onKeyboardFocusChange = { keyboardFocusPos = it },
                    onClearSelection = onClearSelection,
                    onCellActivated = onCellActivated,
                    onToggleMute = onToggleMute,
                    onOpenRules = { isRulesDialogOpen = true },
                    onStartNewGame = handleStartNewGame,
                )

                LayoutMode.TABLETOP_HINGE -> TabletopHingeGameLayout(
                    uiState = uiState,
                    metrics = metrics,
                    keyboardFocusPos = keyboardFocusPos,
                    boardFocusRequester = boardFocusRequester,
                    onKeyboardFocusChange = { keyboardFocusPos = it },
                    onClearSelection = onClearSelection,
                    onCellActivated = onCellActivated,
                    onToggleMute = onToggleMute,
                    onOpenRules = { isRulesDialogOpen = true },
                    onStartNewGame = handleStartNewGame,
                )
            }

            val windowInfo = LocalWindowInfo.current
            LaunchedEffect(windowInfo.isWindowFocused, metrics.mode, isRulesDialogOpen, uiState.isGameOver) {
                if (windowInfo.isWindowFocused && !isRulesDialogOpen && !uiState.isGameOver) {
                    runCatching { boardFocusRequester.requestFocus() }
                }
            }
        }

        if (isRulesDialogOpen && !uiState.isGameOver) {
            RulesDialog(
                onDismissRequest = { isRulesDialogOpen = false },
                onStartNewGame = handleStartNewGame,
                onToggleMute = onToggleMute,
            )
        }

        if (uiState.isGameOver) {
            GameOverDialog(
                score = uiState.score,
                bestScore = uiState.bestScore,
                prevBestBeforeRun = uiState.prevBestBeforeRun,
                isNewBest = uiState.isNewBest,
                confettiEventId = uiState.confettiEventId,
                onConfettiFinished = onConfettiFinished,
                onStartNewGame = handleStartNewGame,
                onToggleMute = onToggleMute,
            )
        }
    }
}

@Composable
private fun StackedGameLayout(
    uiState: GameUiState,
    metrics: AdaptiveLayoutMetrics,
    keyboardFocusPos: GridPos?,
    boardFocusRequester: FocusRequester,
    onKeyboardFocusChange: (GridPos?) -> Unit,
    onClearSelection: () -> Unit,
    onCellActivated: (GridPos) -> Unit,
    onToggleMute: () -> Unit,
    onOpenRules: () -> Unit,
    onStartNewGame: () -> Unit,
) {
    val containerModifier = if (metrics.needsScrollFallback) {
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(metrics.outerPadding)
    } else {
        Modifier
            .fillMaxSize()
            .padding(metrics.outerPadding)
    }

    Column(
        modifier = containerModifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = if (metrics.needsScrollFallback) {
            Arrangement.spacedBy(metrics.paneGap)
        } else {
            Arrangement.SpaceBetween
        },
    ) {
        ColorLinezTopBar(
            isMuted = uiState.isMuted,
            onToggleMute = onToggleMute,
            onOpenRules = onOpenRules,
            onStartNewGame = onStartNewGame,
            isCompact = metrics.isCompactHeight,
            modifier = Modifier.widthIn(max = metrics.hudMaxWidth),
        )

        StackedHudStrip(
            score = uiState.score,
            bestScore = uiState.bestScore,
            nextColors = uiState.nextColors,
            nextOrbSize = metrics.nextOrbSize,
            isCompactHeight = metrics.isCompactHeight,
            modifier = Modifier.widthIn(max = metrics.hudMaxWidth),
        )

        val boardContainerModifier = if (metrics.needsScrollFallback) {
            Modifier.fillMaxWidth()
        } else {
            Modifier
                .weight(1f)
                .fillMaxWidth()
        }
        Box(
            modifier = boardContainerModifier,
            contentAlignment = Alignment.Center,
        ) {
            GameBoard(
                board = uiState.board,
                boardSize = metrics.boardSize,
                framePadding = metrics.boardFramePadding,
                cellGap = metrics.cellGap,
                selectedPos = uiState.selectedPos,
                spawningPositions = uiState.spawningPositions,
                clearingPositions = uiState.clearingPositions,
                shakingPos = uiState.shakingPos,
                floatingScore = uiState.floatingScore,
                onCellClick = onCellActivated,
                keyboardFocusPos = keyboardFocusPos,
                onKeyboardFocusChange = onKeyboardFocusChange,
                onClearSelection = onClearSelection,
                boardFocusRequester = boardFocusRequester,
            )
        }

        StackedFooterBar(
            statusMessage = uiState.statusMessage,
            freeCells = uiState.freeCellCount,
            modifier = Modifier.widthIn(max = metrics.hudMaxWidth),
        )
    }
}

@Composable
private fun WideGameLayout(
    uiState: GameUiState,
    metrics: AdaptiveLayoutMetrics,
    availableHeight: Dp,
    keyboardFocusPos: GridPos?,
    boardFocusRequester: FocusRequester,
    onKeyboardFocusChange: (GridPos?) -> Unit,
    onClearSelection: () -> Unit,
    onCellActivated: (GridPos) -> Unit,
    onToggleMute: () -> Unit,
    onOpenRules: () -> Unit,
    onStartNewGame: () -> Unit,
) {
    val topBarGap = if (metrics.topBarHeight > 0.dp) 12.dp else 0.dp
    val maxSidePanelHeight = (availableHeight - metrics.outerPadding * 2 - metrics.topBarHeight - topBarGap)
        .coerceAtLeast(metrics.boardSize)

    val containerModifier = if (metrics.needsScrollFallback) {
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(metrics.outerPadding)
    } else {
        Modifier
            .fillMaxSize()
            .padding(metrics.outerPadding)
    }

    Column(
        modifier = containerModifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (metrics.topBarHeight > 0.dp) {
            ColorLinezTopBar(
                isMuted = uiState.isMuted,
                onToggleMute = onToggleMute,
                onOpenRules = onOpenRules,
                onStartNewGame = onStartNewGame,
                isCompact = false,
                modifier = Modifier.widthIn(max = metrics.hudMaxWidth),
            )
            Spacer(modifier = Modifier.height(topBarGap))
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(metrics.paneGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GameBoard(
                board = uiState.board,
                boardSize = metrics.boardSize,
                framePadding = metrics.boardFramePadding,
                cellGap = metrics.cellGap,
                selectedPos = uiState.selectedPos,
                spawningPositions = uiState.spawningPositions,
                clearingPositions = uiState.clearingPositions,
                shakingPos = uiState.shakingPos,
                floatingScore = uiState.floatingScore,
                onCellClick = onCellActivated,
                keyboardFocusPos = keyboardFocusPos,
                onKeyboardFocusChange = onKeyboardFocusChange,
                onClearSelection = onClearSelection,
                boardFocusRequester = boardFocusRequester,
            )

            SideHudPanel(
                score = uiState.score,
                bestScore = uiState.bestScore,
                nextColors = uiState.nextColors,
                freeCells = uiState.freeCellCount,
                statusMessage = uiState.statusMessage,
                isMuted = uiState.isMuted,
                metrics = metrics,
                onToggleMute = onToggleMute,
                onOpenRules = onOpenRules,
                onStartNewGame = onStartNewGame,
                modifier = Modifier.heightIn(max = maxSidePanelHeight),
            )
        }
    }
}

@Composable
private fun BookHingeGameLayout(
    uiState: GameUiState,
    metrics: AdaptiveLayoutMetrics,
    keyboardFocusPos: GridPos?,
    boardFocusRequester: FocusRequester,
    onKeyboardFocusChange: (GridPos?) -> Unit,
    onClearSelection: () -> Unit,
    onCellActivated: (GridPos) -> Unit,
    onToggleMute: () -> Unit,
    onOpenRules: () -> Unit,
    onStartNewGame: () -> Unit,
) {
    Row(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .width(metrics.hingePrimaryPaneExtent)
                .fillMaxHeight()
                .padding(metrics.outerPadding),
            contentAlignment = Alignment.Center,
        ) {
            if (metrics.boardInPrimaryPane) {
                GameBoard(
                    board = uiState.board,
                    boardSize = metrics.boardSize,
                    framePadding = metrics.boardFramePadding,
                    cellGap = metrics.cellGap,
                    selectedPos = uiState.selectedPos,
                    spawningPositions = uiState.spawningPositions,
                    clearingPositions = uiState.clearingPositions,
                    shakingPos = uiState.shakingPos,
                    floatingScore = uiState.floatingScore,
                    onCellClick = onCellActivated,
                    keyboardFocusPos = keyboardFocusPos,
                    onKeyboardFocusChange = onKeyboardFocusChange,
                    onClearSelection = onClearSelection,
                    boardFocusRequester = boardFocusRequester,
                )
            } else {
                SideHudPanel(
                    score = uiState.score,
                    bestScore = uiState.bestScore,
                    nextColors = uiState.nextColors,
                    freeCells = uiState.freeCellCount,
                    statusMessage = uiState.statusMessage,
                    isMuted = uiState.isMuted,
                    metrics = metrics,
                    onToggleMute = onToggleMute,
                    onOpenRules = onOpenRules,
                    onStartNewGame = onStartNewGame,
                )
            }
        }

        Spacer(modifier = Modifier.width(metrics.hingeGap))

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(metrics.outerPadding),
            contentAlignment = Alignment.Center,
        ) {
            if (metrics.boardInPrimaryPane) {
                SideHudPanel(
                    score = uiState.score,
                    bestScore = uiState.bestScore,
                    nextColors = uiState.nextColors,
                    freeCells = uiState.freeCellCount,
                    statusMessage = uiState.statusMessage,
                    isMuted = uiState.isMuted,
                    metrics = metrics,
                    onToggleMute = onToggleMute,
                    onOpenRules = onOpenRules,
                    onStartNewGame = onStartNewGame,
                )
            } else {
                GameBoard(
                    board = uiState.board,
                    boardSize = metrics.boardSize,
                    framePadding = metrics.boardFramePadding,
                    cellGap = metrics.cellGap,
                    selectedPos = uiState.selectedPos,
                    spawningPositions = uiState.spawningPositions,
                    clearingPositions = uiState.clearingPositions,
                    shakingPos = uiState.shakingPos,
                    floatingScore = uiState.floatingScore,
                    onCellClick = onCellActivated,
                    keyboardFocusPos = keyboardFocusPos,
                    onKeyboardFocusChange = onKeyboardFocusChange,
                    onClearSelection = onClearSelection,
                    boardFocusRequester = boardFocusRequester,
                )
            }
        }
    }
}

@Composable
private fun TabletopHingeGameLayout(
    uiState: GameUiState,
    metrics: AdaptiveLayoutMetrics,
    keyboardFocusPos: GridPos?,
    boardFocusRequester: FocusRequester,
    onKeyboardFocusChange: (GridPos?) -> Unit,
    onClearSelection: () -> Unit,
    onCellActivated: (GridPos) -> Unit,
    onToggleMute: () -> Unit,
    onOpenRules: () -> Unit,
    onStartNewGame: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(metrics.hingePrimaryPaneExtent)
                .padding(metrics.outerPadding),
            contentAlignment = Alignment.Center,
        ) {
            GameBoard(
                board = uiState.board,
                boardSize = metrics.boardSize,
                framePadding = metrics.boardFramePadding,
                cellGap = metrics.cellGap,
                selectedPos = uiState.selectedPos,
                spawningPositions = uiState.spawningPositions,
                clearingPositions = uiState.clearingPositions,
                shakingPos = uiState.shakingPos,
                floatingScore = uiState.floatingScore,
                onCellClick = onCellActivated,
                keyboardFocusPos = keyboardFocusPos,
                onKeyboardFocusChange = onKeyboardFocusChange,
                onClearSelection = onClearSelection,
                boardFocusRequester = boardFocusRequester,
            )
        }

        Spacer(modifier = Modifier.height(metrics.hingeGap))

        val bottomModifier = if (metrics.needsScrollFallback) {
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(metrics.outerPadding)
        } else {
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(metrics.outerPadding)
        }

        Column(
            modifier = bottomModifier,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        ) {
            ColorLinezTopBar(
                isMuted = uiState.isMuted,
                onToggleMute = onToggleMute,
                onOpenRules = onOpenRules,
                onStartNewGame = onStartNewGame,
                isCompact = metrics.isCompactHeight,
                modifier = Modifier.widthIn(max = metrics.hudMaxWidth),
            )
            StackedHudStrip(
                score = uiState.score,
                bestScore = uiState.bestScore,
                nextColors = uiState.nextColors,
                nextOrbSize = metrics.nextOrbSize,
                isCompactHeight = metrics.isCompactHeight,
                modifier = Modifier.widthIn(max = metrics.hudMaxWidth),
            )
            StackedFooterBar(
                statusMessage = uiState.statusMessage,
                freeCells = uiState.freeCellCount,
                modifier = Modifier.widthIn(max = metrics.hudMaxWidth),
            )
        }
    }
}

private fun previewUiState(): GameUiState = GameUiState(
    board = Board.EMPTY.withCells(
        mapOf(
            GridPos(1, 3) to BallColor.CYAN,
            GridPos(2, 6) to BallColor.RED,
            GridPos(2, 7) to BallColor.BROWN,
            GridPos(3, 6) to BallColor.GREEN,
            GridPos(4, 1) to BallColor.CYAN,
            GridPos(4, 2) to BallColor.CYAN,
            GridPos(4, 4) to BallColor.CYAN,
            GridPos(4, 5) to BallColor.CYAN,
            GridPos(6, 2) to BallColor.YELLOW,
            GridPos(6, 5) to BallColor.BLUE,
            GridPos(7, 7) to BallColor.MAGENTA,
        ),
    ),
    nextColors = listOf(BallColor.RED, BallColor.YELLOW, BallColor.GREEN),
    score = 128,
    bestScore = 340,
    prevBestBeforeRun = 340,
    selectedPos = GridPos(1, 3),
    statusMessage = "Tap a reachable empty cell",
    isLoaded = true,
)

@Preview(name = "Phone Portrait (390x844)", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun GameScreenPhonePortraitPreview() {
    ColorLinezTheme(darkTheme = false) {
        GameScreenContent(
            uiState = previewUiState(),
            onCellActivated = {},
            onToggleMute = {},
            onStartNewGame = {},
            onConfettiFinished = {},
        )
    }
}

@Preview(name = "Phone Landscape (844x390)", showBackground = true, widthDp = 844, heightDp = 390)
@Composable
fun GameScreenPhoneLandscapePreview() {
    ColorLinezTheme(darkTheme = true) {
        GameScreenContent(
            uiState = previewUiState(),
            onCellActivated = {},
            onToggleMute = {},
            onStartNewGame = {},
            onConfettiFinished = {},
        )
    }
}

@Preview(name = "Foldable Unfolded (674x840)", showBackground = true, widthDp = 674, heightDp = 840)
@Composable
fun GameScreenFoldablePreview() {
    ColorLinezTheme(darkTheme = false) {
        GameScreenContent(
            uiState = previewUiState(),
            onCellActivated = {},
            onToggleMute = {},
            onStartNewGame = {},
            onConfettiFinished = {},
        )
    }
}

@Preview(name = "Tablet (1024x768)", showBackground = true, widthDp = 1024, heightDp = 768)
@Composable
fun GameScreenTabletPreview() {
    ColorLinezTheme(darkTheme = true) {
        GameScreenContent(
            uiState = previewUiState(),
            onCellActivated = {},
            onToggleMute = {},
            onStartNewGame = {},
            onConfettiFinished = {},
        )
    }
}

@Preview(name = "Desktop (1280x800)", showBackground = true, widthDp = 1280, heightDp = 800)
@Composable
fun GameScreenDesktopPreview() {
    ColorLinezTheme(darkTheme = false) {
        GameScreenContent(
            uiState = previewUiState(),
            onCellActivated = {},
            onToggleMute = {},
            onStartNewGame = {},
            onConfettiFinished = {},
        )
    }
}
