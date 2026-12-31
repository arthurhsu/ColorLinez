package com.resomi.tinygamez.colorlinez.ui.game

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min

/** High-level adaptive layout posture for the ColorLinez screen. */
enum class LayoutMode {
    STACKED,
    WIDE,
    BOOK_HINGE,
    TABLETOP_HINGE,
}

/** Pure-Kotlin hinge orientation mapped from Jetpack WindowManager's `FoldingFeature`. */
enum class HingeOrientation {
    VERTICAL,
    HORIZONTAL,
}

/** Pure-Kotlin description of a separating or half-opened foldable hinge in root coordinates. */
@Immutable
data class HingeLayout(
    val orientation: HingeOrientation,
    val startEdgeDp: Dp,
    val thicknessDp: Dp,
)

/** Computed layout dimensions guaranteeing a square 9×9 board across all form factors. */
@Immutable
data class AdaptiveLayoutMetrics(
    val mode: LayoutMode,
    val isCompactHeight: Boolean,
    val isDesktopLike: Boolean,
    val showBottomNewGameButton: Boolean,
    val stackCompactSideHeader: Boolean,
    val outerPadding: Dp,
    val paneGap: Dp,
    val topBarHeight: Dp,
    val sidePanelWidth: Dp,
    val hudMaxWidth: Dp,
    val boardSize: Dp,
    val boardFramePadding: Dp,
    val cellGap: Dp,
    val nextOrbSize: Dp,
    val hingePrimaryPaneExtent: Dp = 0.dp,
    val hingeGap: Dp = 0.dp,
    val boardInPrimaryPane: Boolean = true,
    val needsScrollFallback: Boolean = false,
) {
    companion object {
        private val MIN_STACKED_BOARD: Dp = 156.dp
        private val MIN_WIDE_BOARD: Dp = 180.dp
        private val MIN_HINGE_PANE: Dp = 200.dp

        fun compute(
            maxWidth: Dp,
            maxHeight: Dp,
            hinge: HingeLayout? = null,
        ): AdaptiveLayoutMetrics {
            if (hinge != null) {
                computeHingeLayout(maxWidth, maxHeight, hinge)?.let { return it }
            }

            val stacked = computeStacked(maxWidth, maxHeight)
            if (maxWidth < 600.dp) return stacked

            val wide = computeWide(maxWidth, maxHeight)
            return if (maxWidth.value > maxHeight.value * 1.15f ||
                wide.boardSize.value >= stacked.boardSize.value * 0.92f
            ) {
                wide
            } else {
                stacked
            }
        }

        private fun computeHingeLayout(
            maxWidth: Dp,
            maxHeight: Dp,
            hinge: HingeLayout,
        ): AdaptiveLayoutMetrics? {
            val thickness = hinge.thicknessDp.coerceAtLeast(0.dp)
            return when (hinge.orientation) {
                HingeOrientation.VERTICAL -> {
                    val leftW = hinge.startEdgeDp
                    val rightW = maxWidth - leftW - thickness
                    if (leftW < MIN_HINGE_PANE ||
                        rightW < MIN_HINGE_PANE ||
                        maxHeight < MIN_HINGE_PANE
                    ) {
                        return null
                    }
                    val pad = 16.dp
                    val boardInLeft = leftW >= rightW
                    val boardPaneW = if (boardInLeft) leftW else rightW
                    val hudPaneW = if (boardInLeft) rightW else leftW
                    val availBoardW = (boardPaneW - pad * 2).coerceAtLeast(0.dp)
                    val availBoardH = (maxHeight - pad * 2).coerceAtLeast(0.dp)
                    val boardSize = min(availBoardW, availBoardH)
                    val sideW = (hudPaneW - pad * 2).coerceAtLeast(0.dp)
                    val isCompactH = maxHeight < 500.dp
                    AdaptiveLayoutMetrics(
                        mode = LayoutMode.BOOK_HINGE,
                        isCompactHeight = isCompactH,
                        isDesktopLike = false,
                        showBottomNewGameButton = !isCompactH && boardSize >= 320.dp,
                        stackCompactSideHeader = sideW < 236.dp,
                        outerPadding = pad,
                        paneGap = thickness,
                        topBarHeight = 0.dp,
                        sidePanelWidth = sideW,
                        hudMaxWidth = sideW,
                        boardSize = boardSize,
                        boardFramePadding = framePaddingFor(boardSize),
                        cellGap = cellGapFor(boardSize),
                        nextOrbSize = if (isCompactH) 22.dp else 26.dp,
                        hingePrimaryPaneExtent = leftW,
                        hingeGap = thickness,
                        boardInPrimaryPane = boardInLeft,
                    )
                }

                HingeOrientation.HORIZONTAL -> {
                    val topH = hinge.startEdgeDp
                    val bottomH = maxHeight - topH - thickness
                    if (topH < MIN_HINGE_PANE ||
                        bottomH < 180.dp ||
                        maxWidth < MIN_HINGE_PANE
                    ) {
                        return null
                    }
                    val pad = 14.dp
                    val availBoardW = (maxWidth - pad * 2).coerceAtLeast(0.dp)
                    val availBoardH = (topH - pad * 2).coerceAtLeast(0.dp)
                    val boardSize = min(availBoardW, availBoardH)
                    val hudMaxW = min(availBoardW, maxOf(boardSize, 320.dp))
                    AdaptiveLayoutMetrics(
                        mode = LayoutMode.TABLETOP_HINGE,
                        isCompactHeight = bottomH < 240.dp,
                        isDesktopLike = false,
                        showBottomNewGameButton = false,
                        stackCompactSideHeader = false,
                        outerPadding = pad,
                        paneGap = thickness,
                        topBarHeight = 48.dp,
                        sidePanelWidth = 0.dp,
                        hudMaxWidth = hudMaxW,
                        boardSize = boardSize,
                        boardFramePadding = framePaddingFor(boardSize),
                        cellGap = cellGapFor(boardSize),
                        nextOrbSize = 24.dp,
                        hingePrimaryPaneExtent = topH,
                        hingeGap = thickness,
                        boardInPrimaryPane = true,
                        needsScrollFallback = bottomH < 210.dp,
                    )
                }
            }
        }

        private fun computeStacked(maxWidth: Dp, maxHeight: Dp): AdaptiveLayoutMetrics {
            val isTinyH = maxHeight < 480.dp
            val pad = when {
                isTinyH -> 8.dp
                maxWidth < 420.dp -> 10.dp
                else -> 20.dp
            }
            val topBarH = 48.dp
            val hudH = when {
                isTinyH -> 58.dp
                maxWidth < 420.dp -> 70.dp
                else -> 78.dp
            }
            val footerH = 28.dp
            val vGaps = if (isTinyH) 14.dp else 24.dp

            val availW = (maxWidth - pad * 2).coerceAtLeast(0.dp)
            val rawAvailH = maxHeight - pad * 2 - topBarH - hudH - footerH - vGaps
            val needsScroll = rawAvailH < 180.dp
            val clampedH = rawAvailH.coerceAtLeast(MIN_STACKED_BOARD)
            val boardSize = min(availW, clampedH)
            val hudMaxW = min(availW, maxOf(boardSize, 280.dp))
            val nextOrb = when {
                boardSize < 250.dp -> 16.dp
                maxWidth < 400.dp -> 20.dp
                else -> 24.dp
            }

            return AdaptiveLayoutMetrics(
                mode = LayoutMode.STACKED,
                isCompactHeight = isTinyH,
                isDesktopLike = false,
                showBottomNewGameButton = false,
                stackCompactSideHeader = false,
                outerPadding = pad,
                paneGap = if (isTinyH) 6.dp else 10.dp,
                topBarHeight = topBarH,
                sidePanelWidth = 0.dp,
                hudMaxWidth = hudMaxW,
                boardSize = boardSize,
                boardFramePadding = framePaddingFor(boardSize),
                cellGap = cellGapFor(boardSize),
                nextOrbSize = nextOrb,
                needsScrollFallback = needsScroll,
            )
        }

        private fun computeWide(maxWidth: Dp, maxHeight: Dp): AdaptiveLayoutMetrics {
            val isCompactH = maxHeight < 500.dp
            val isDesktopLike = maxWidth >= 1100.dp && maxHeight >= 620.dp
            val pad = if (isCompactH) 10.dp else 22.dp
            val gap = if (isCompactH) 14.dp else 24.dp
            val sideW = when {
                isCompactH -> if (maxWidth >= 660.dp) 244.dp else 210.dp
                maxWidth >= 1100.dp -> 276.dp
                else -> 244.dp
            }
            val topBarH = if (isCompactH) 0.dp else 48.dp
            val topBarGap = if (topBarH > 0.dp) 12.dp else 0.dp

            val availW = (maxWidth - pad * 2 - sideW - gap).coerceAtLeast(0.dp)
            val rawAvailH = maxHeight - pad * 2 - topBarH - topBarGap
            val needsScroll = rawAvailH < MIN_WIDE_BOARD
            val availH = rawAvailH.coerceAtLeast(MIN_WIDE_BOARD)
            val boardSize = min(availW, availH)

            return AdaptiveLayoutMetrics(
                mode = LayoutMode.WIDE,
                isCompactHeight = isCompactH,
                isDesktopLike = isDesktopLike,
                showBottomNewGameButton = !isCompactH && boardSize >= 360.dp,
                stackCompactSideHeader = isCompactH && sideW < 236.dp,
                outerPadding = pad,
                paneGap = gap,
                topBarHeight = topBarH,
                sidePanelWidth = sideW,
                hudMaxWidth = boardSize + gap + sideW,
                boardSize = boardSize,
                boardFramePadding = framePaddingFor(boardSize),
                cellGap = cellGapFor(boardSize),
                nextOrbSize = if (isCompactH) 22.dp else 28.dp,
                needsScrollFallback = needsScroll,
            )
        }

        private fun framePaddingFor(boardSize: Dp): Dp = when {
            boardSize >= 460.dp -> 8.dp
            boardSize >= 260.dp -> 5.dp
            else -> 4.dp
        }

        private fun cellGapFor(boardSize: Dp): Dp = when {
            boardSize >= 460.dp -> 4.dp
            boardSize >= 260.dp -> 2.5.dp
            else -> 2.dp
        }
    }
}
