package com.resomi.tinygamez.colorlinez.ui.game

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.resomi.tinygamez.colorlinez.domain.BallColor
import com.resomi.tinygamez.colorlinez.domain.Board
import com.resomi.tinygamez.colorlinez.domain.GameEngine
import com.resomi.tinygamez.colorlinez.domain.GridPos
import com.resomi.tinygamez.colorlinez.ui.theme.ColorLinezTheme
import com.resomi.tinygamez.colorlinez.ui.theme.LocalBoardColors
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/** Stable test-tag prefix helpers for the 9×9 board. */
object BoardTestTags {
    const val BOARD_SURFACE: String = "board_surface"

    fun cell(row: Int, col: Int): String = "cell_${row}_${col}"
}

/** Interactive 9×9 ColorLinez board with bounce, spawn, clear, shake, and floating-score animations. */
@Composable
fun GameBoard(
    board: Board,
    boardSize: Dp,
    framePadding: Dp,
    cellGap: Dp,
    selectedPos: GridPos?,
    spawningPositions: Set<GridPos>,
    clearingPositions: Set<GridPos>,
    shakingPos: GridPos?,
    floatingScore: FloatingScore?,
    onCellClick: (GridPos) -> Unit,
    keyboardFocusPos: GridPos? = null,
    onKeyboardFocusChange: (GridPos?) -> Unit = {},
    onClearSelection: () -> Unit = {},
    boardFocusRequester: FocusRequester? = null,
    modifier: Modifier = Modifier,
) {
    val boardColors = LocalBoardColors.current
    val context = LocalContext.current
    val boardShape = RoundedCornerShape(16.dp)
    val cellShape = RoundedCornerShape(8.dp)

    val noDropPointerIcon = remember(context) {
        runCatching {
            PointerIcon(
                android.view.PointerIcon.getSystemIcon(
                    context,
                    android.view.PointerIcon.TYPE_NO_DROP,
                ),
            )
        }.getOrDefault(PointerIcon.Default)
    }

    var hoveredPos by remember { mutableStateOf<GridPos?>(null) }
    val handleHoverEnter: (GridPos) -> Unit = remember(onKeyboardFocusChange) {
        { pos ->
            hoveredPos = pos
            onKeyboardFocusChange(null)
        }
    }
    val handleHoverExit: (GridPos) -> Unit = remember {
        { exited -> if (hoveredPos == exited) hoveredPos = null }
    }
    val handleCellClick: (GridPos) -> Unit = remember(onCellClick, onKeyboardFocusChange) {
        { pos ->
            onKeyboardFocusChange(null)
            onCellClick(pos)
        }
    }

    val previewTarget = hoveredPos ?: keyboardFocusPos
    val hoverPreview = remember(board, selectedPos, previewTarget) {
        if (selectedPos != null && previewTarget != null && board[previewTarget] == null) {
            val path = GameEngine.findShortestPath(board, selectedPos, previewTarget)
            if (path != null) {
                HoverPreviewState(pathCells = path.toSet(), blockedPos = null)
            } else {
                HoverPreviewState(pathCells = emptySet(), blockedPos = previewTarget)
            }
        } else {
            HoverPreviewState.EMPTY
        }
    }

    val innerBoardSize = (boardSize - framePadding * 2).coerceAtLeast(0.dp)
    val cellSize = ((innerBoardSize - cellGap * (Board.SIZE - 1)) / Board.SIZE).coerceAtLeast(0.dp)
    val orbSize = (cellSize * 0.76f).coerceAtLeast(10.dp)
    val pathDotSize = (cellSize * 0.22f).coerceIn(5.dp, 10.dp)

    val focusModifier = if (boardFocusRequester != null) {
        Modifier.focusRequester(boardFocusRequester)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .boardKeyboardNavigation(
                keyboardFocusPos = keyboardFocusPos,
                hasSelectedBall = selectedPos != null,
                onKeyboardFocusChange = onKeyboardFocusChange,
                onActivateCell = onCellClick,
                onClearSelection = onClearSelection,
            )
            .then(focusModifier)
            .focusable()
            .size(boardSize)
            .testTag(BoardTestTags.BOARD_SURFACE)
            .shadow(elevation = 8.dp, shape = boardShape)
            .clip(boardShape)
            .background(boardColors.boardFrame)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.type == PointerEventType.Exit) {
                            hoveredPos = null
                        }
                    }
                }
            }
            .padding(framePadding),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(cellGap),
        ) {
            for (row in 0 until Board.SIZE) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(cellGap),
                ) {
                    for (col in 0 until Board.SIZE) {
                        val pos = GridPos(row, col)
                        val ballColor = board[pos]
                        val isSelected = selectedPos == pos
                        val isSpawning = pos in spawningPositions
                        val isClearing = pos in clearingPositions
                        val isShaking = shakingPos == pos
                        val isHovered = hoveredPos == pos
                        val isKeyboardFocused = keyboardFocusPos == pos
                        val isPreviewTarget = previewTarget == pos
                        val isPathStep = pos in hoverPreview.pathCells
                        val isHoverBlocked = hoverPreview.blockedPos == pos
                        val pointerIcon = when {
                            isHoverBlocked -> noDropPointerIcon
                            ballColor != null || isPathStep -> PointerIcon.Hand
                            else -> PointerIcon.Default
                        }

                        BoardCell(
                            pos = pos,
                            ballColor = ballColor,
                            orbSize = orbSize,
                            pathDotSize = pathDotSize,
                            cellShape = cellShape,
                            isSelected = isSelected,
                            isSpawning = isSpawning,
                            isClearing = isClearing,
                            isShaking = isShaking,
                            isHovered = isHovered,
                            isKeyboardFocused = isKeyboardFocused,
                            isPreviewTarget = isPreviewTarget,
                            isPathStep = isPathStep,
                            isHoverBlocked = isHoverBlocked,
                            pointerIcon = pointerIcon,
                            onHoverEnter = handleHoverEnter,
                            onHoverExit = handleHoverExit,
                            onCellClick = handleCellClick,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize(),
                        )
                    }
                }
            }
        }

        if (floatingScore != null) {
            FloatingScoreBadge(
                floatingScore = floatingScore,
                innerBoardSize = innerBoardSize,
                modifier = Modifier.align(Alignment.TopStart),
            )
        }
    }
}

private data class HoverPreviewState(
    val pathCells: Set<GridPos>,
    val blockedPos: GridPos?,
) {
    companion object {
        val EMPTY: HoverPreviewState = HoverPreviewState(emptySet(), null)
    }
}

@Composable
private fun BoardCell(
    pos: GridPos,
    ballColor: BallColor?,
    orbSize: Dp,
    pathDotSize: Dp,
    cellShape: RoundedCornerShape,
    isSelected: Boolean,
    isSpawning: Boolean,
    isClearing: Boolean,
    isShaking: Boolean,
    isHovered: Boolean,
    isKeyboardFocused: Boolean,
    isPreviewTarget: Boolean,
    isPathStep: Boolean,
    isHoverBlocked: Boolean,
    pointerIcon: PointerIcon,
    onHoverEnter: (GridPos) -> Unit,
    onHoverExit: (GridPos) -> Unit,
    onCellClick: (GridPos) -> Unit,
    modifier: Modifier = Modifier,
) {
    val boardColors = LocalBoardColors.current
    val density = LocalDensity.current

    val shakeOffsetPx = remember { Animatable(0f) }
    LaunchedEffect(isShaking) {
        if (isShaking) {
            val amp = with(density) { 3.dp.toPx() }
            shakeOffsetPx.snapTo(0f)
            shakeOffsetPx.animateTo(
                targetValue = 0f,
                animationSpec = keyframes {
                    durationMillis = 220
                    -amp at 55
                    amp at 110
                    -amp * 0.65f at 165
                    0f at 220
                },
            )
        } else {
            shakeOffsetPx.snapTo(0f)
        }
    }

    val backgroundColor = when {
        isSelected -> MaterialTheme.colorScheme.primaryContainer
        isHoverBlocked -> boardColors.cellBlocked
        isHovered && (ballColor != null || isPathStep) -> boardColors.cellHover
        (pos.row + pos.col) % 2 == 1 -> boardColors.cellAlt
        else -> boardColors.cellBg
    }
    val borderColor = when {
        isKeyboardFocused -> boardColors.kbFocusRing
        isSelected -> MaterialTheme.colorScheme.primary
        else -> boardColors.cellBorder
    }
    val borderWidth = if (isKeyboardFocused) 2.dp else 1.dp

    val cellDescription = if (ballColor != null) {
        "Row ${pos.row + 1}, Column ${pos.col + 1}, ${ballColor.displayName()} ball"
    } else {
        "Row ${pos.row + 1}, Column ${pos.col + 1}, empty"
    }

    Box(
        modifier = modifier
            .offset { IntOffset(shakeOffsetPx.value.roundToInt(), 0) }
            .testTag(BoardTestTags.cell(pos.row, pos.col))
            .clip(cellShape)
            .background(backgroundColor)
            .border(BorderStroke(borderWidth, borderColor), cellShape)
            .pointerHoverIcon(pointerIcon)
            .pointerInput(pos) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        when (event.type) {
                            PointerEventType.Enter -> onHoverEnter(pos)
                            PointerEventType.Exit -> onHoverExit(pos)
                        }
                    }
                }
            }
            .semantics {
                contentDescription = cellDescription
                selected = isSelected
            }
            .focusProperties { canFocus = false }
            .clickable(role = Role.Button) { onCellClick(pos) },
        contentAlignment = Alignment.Center,
    ) {
        if (ballColor != null) {
            AnimatedBoardOrb(
                color = ballColor,
                orbSize = orbSize,
                isSelected = isSelected,
                isSpawning = isSpawning,
                isClearing = isClearing,
            )
        } else if (isPathStep) {
            Box(
                modifier = Modifier
                    .size(pathDotSize)
                    .clip(CircleShape)
                    .background(
                        MaterialTheme.colorScheme.primary.copy(
                            alpha = if (isPreviewTarget) 0.85f else 0.45f,
                        ),
                    ),
            )
        }
    }
}

@Composable
private fun AnimatedBoardOrb(
    color: BallColor,
    orbSize: Dp,
    isSelected: Boolean,
    isSpawning: Boolean,
    isClearing: Boolean,
) {
    val scaleAnim = remember { Animatable(1f) }
    val alphaAnim = remember { Animatable(1f) }

    val bounceState = if (isSelected && !isClearing) {
        val bounceTransition = rememberInfiniteTransition(label = "selected_orb_bounce")
        bounceTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 310, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "bounce_progress",
        )
    } else {
        null
    }

    LaunchedEffect(isSpawning, isClearing) {
        when {
            isClearing -> {
                alphaAnim.snapTo(1f)
                scaleAnim.snapTo(1f)
                launch {
                    alphaAnim.animateTo(
                        targetValue = 0f,
                        animationSpec = keyframes {
                            durationMillis = 280
                            0.95f at 120
                            0f at 280
                        },
                    )
                }
                scaleAnim.animateTo(
                    targetValue = 0.05f,
                    animationSpec = keyframes {
                        durationMillis = 280
                        1.24f at 120
                        0.05f at 280
                    },
                )
            }

            isSpawning -> {
                alphaAnim.snapTo(1f)
                scaleAnim.snapTo(0.15f)
                scaleAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium,
                    ),
                )
            }

            else -> {
                alphaAnim.snapTo(1f)
                scaleAnim.snapTo(1f)
            }
        }
    }

    GlossyOrb(
        color = color,
        modifier = Modifier
            .size(orbSize)
            .graphicsLayer {
                val bounceProgress = bounceState?.value ?: 0f
                val bounceScale = if (isSelected && !isClearing) 1.04f + 0.04f * bounceProgress else 1f
                val bounceLiftFraction = if (isSelected && !isClearing) -0.13f * bounceProgress else 0f
                val combinedScale = scaleAnim.value * bounceScale
                scaleX = combinedScale
                scaleY = combinedScale
                translationY = size.height * bounceLiftFraction
                alpha = alphaAnim.value
            },
    )
}

@Composable
private fun FloatingScoreBadge(
    floatingScore: FloatingScore,
    innerBoardSize: Dp,
    modifier: Modifier = Modifier,
) {
    val progress = remember(floatingScore.id) { Animatable(0f) }
    var badgeSize by remember { mutableStateOf(IntSize.Zero) }

    LaunchedEffect(floatingScore.id) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        )
    }

    val density = LocalDensity.current
    val innerPx = with(density) { innerBoardSize.toPx() }
    val innerPxInt = innerPx.roundToInt()
    val anchorX = ((floatingScore.pos.col + 0.5f) / Board.SIZE) * innerPx
    val anchorY = ((floatingScore.pos.row + 0.5f) / Board.SIZE) * innerPx
    val maxRisePx = with(density) { 28.dp.toPx() }

    Surface(
        modifier = modifier
            .onSizeChanged { badgeSize = it }
            .offset {
                val risePx = maxRisePx * progress.value
                val maxX = (innerPxInt - badgeSize.width).coerceAtLeast(0)
                val maxY = (innerPxInt - badgeSize.height).coerceAtLeast(0)
                val rawX = (anchorX - badgeSize.width / 2f).roundToInt()
                val rawY = (anchorY - badgeSize.height / 2f - risePx).roundToInt()
                IntOffset(
                    x = rawX.coerceIn(0, maxX),
                    y = rawY.coerceIn(0, maxY),
                )
            }
            .graphicsLayer {
                val p = progress.value
                alpha = when {
                    p < 0.2f -> p / 0.2f
                    p > 0.75f -> ((1f - p) / 0.25f).coerceIn(0f, 1f)
                    else -> 1f
                }
            },
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        shadowElevation = 6.dp,
    ) {
        Text(
            text = floatingScore.text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

private fun BallColor.displayName(): String = when (this) {
    BallColor.RED -> "Red"
    BallColor.YELLOW -> "Yellow"
    BallColor.BLUE -> "Blue"
    BallColor.GREEN -> "Green"
    BallColor.CYAN -> "Cyan"
    BallColor.MAGENTA -> "Magenta"
    BallColor.BROWN -> "Brown"
}

private fun previewBoard(): Board = Board.EMPTY.withCells(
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
)

@Preview(name = "GameBoard Light", showBackground = true)
@Composable
fun GameBoardLightPreview() {
    ColorLinezTheme(darkTheme = false) {
        Box(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.background)
                .padding(16.dp),
        ) {
            GameBoard(
                board = previewBoard(),
                boardSize = 360.dp,
                framePadding = 5.dp,
                cellGap = 2.5.dp,
                selectedPos = GridPos(1, 3),
                spawningPositions = emptySet(),
                clearingPositions = emptySet(),
                shakingPos = null,
                floatingScore = FloatingScore(GridPos(4, 4), "+18", 1L),
                onCellClick = {},
            )
        }
    }
}

@Preview(name = "GameBoard Dark", showBackground = true)
@Composable
fun GameBoardDarkPreview() {
    ColorLinezTheme(darkTheme = true) {
        Box(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.background)
                .padding(16.dp),
        ) {
            GameBoard(
                board = previewBoard(),
                boardSize = 360.dp,
                framePadding = 5.dp,
                cellGap = 2.5.dp,
                selectedPos = GridPos(1, 3),
                spawningPositions = emptySet(),
                clearingPositions = emptySet(),
                shakingPos = null,
                floatingScore = FloatingScore(GridPos(4, 4), "+18", 1L),
                onCellClick = {},
            )
        }
    }
}
