package com.resomi.tinygamez.colorlinez.ui.game

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdaptiveLayoutMetricsTest {
    @Test
    fun phonePortrait_usesStackedLayoutAndFitsViewport() {
        val m = AdaptiveLayoutMetrics.compute(390.dp, 844.dp)
        assertEquals(LayoutMode.STACKED, m.mode)
        assertEquals(48.dp, m.topBarHeight)
        assertFalse(m.isDesktopLike)
        assertFalse(m.needsScrollFallback)
        assertTrue(m.boardSize >= 360.dp)
        assertTrue(m.boardSize + m.outerPadding * 2 <= 390.dp)
    }

    @Test
    fun phoneLandscape_usesCompactWideWith244dpSidePanelAndZeroTopBar() {
        val m = AdaptiveLayoutMetrics.compute(844.dp, 390.dp)
        assertEquals(LayoutMode.WIDE, m.mode)
        assertTrue(m.isCompactHeight)
        assertEquals(0.dp, m.topBarHeight)
        assertEquals(244.dp, m.sidePanelWidth)
        assertFalse(m.stackCompactSideHeader)
        assertFalse(m.isDesktopLike)
        assertFalse(m.showBottomNewGameButton)
        assertEquals(370.dp, m.boardSize)
        assertTrue(m.boardSize + m.paneGap + m.sidePanelWidth + m.outerPadding * 2 <= 844.dp)
    }

    @Test
    fun foldableUnfoldedAndNearSquare_stayStackedToMaximizeBoard() {
        val tallFoldable = AdaptiveLayoutMetrics.compute(674.dp, 840.dp)
        assertEquals(LayoutMode.STACKED, tallFoldable.mode)
        assertTrue(tallFoldable.boardSize >= 560.dp)

        val nearSquare = AdaptiveLayoutMetrics.compute(674.dp, 630.dp)
        assertEquals(LayoutMode.STACKED, nearSquare.mode)
        assertTrue(nearSquare.boardSize >= 400.dp)
    }

    @Test
    fun tabletLandscape_usesWideWithoutDesktopControlsCard() {
        val m = AdaptiveLayoutMetrics.compute(1024.dp, 768.dp)
        assertEquals(LayoutMode.WIDE, m.mode)
        assertFalse(m.isCompactHeight)
        assertFalse(m.isDesktopLike)
        assertTrue(m.showBottomNewGameButton)
        assertEquals(48.dp, m.topBarHeight)
        assertTrue(m.boardSize >= 640.dp)
        assertTrue(m.boardSize + m.paneGap + m.sidePanelWidth + m.outerPadding * 2 <= 1024.dp)
    }

    @Test
    fun desktopWindow_usesWideWithDesktopControlsCard() {
        val m = AdaptiveLayoutMetrics.compute(1280.dp, 800.dp)
        assertEquals(LayoutMode.WIDE, m.mode)
        assertTrue(m.isDesktopLike)
        assertTrue(m.showBottomNewGameButton)
        assertEquals(276.dp, m.sidePanelWidth)
        assertTrue(m.boardSize >= 680.dp)
        assertTrue(m.boardSize + m.paneGap + m.sidePanelWidth + m.outerPadding * 2 <= 1280.dp)
    }

    @Test
    fun foldableBookHinge_keepsBoardInsideLeftPaneClearOfCrease() {
        val hinge = HingeLayout(HingeOrientation.VERTICAL, startEdgeDp = 360.dp, thicknessDp = 24.dp)
        val m = AdaptiveLayoutMetrics.compute(744.dp, 840.dp, hinge = hinge)

        assertEquals(LayoutMode.BOOK_HINGE, m.mode)
        assertEquals(360.dp, m.hingePrimaryPaneExtent)
        assertEquals(24.dp, m.hingeGap)
        assertTrue(m.boardSize + m.outerPadding * 2 <= 360.dp)
        assertTrue(m.sidePanelWidth + m.outerPadding * 2 <= 360.dp)
    }

    @Test
    fun foldableTabletopHinge_keepsBoardInsideTopPaneClearOfCrease() {
        val hinge = HingeLayout(HingeOrientation.HORIZONTAL, startEdgeDp = 360.dp, thicknessDp = 20.dp)
        val m = AdaptiveLayoutMetrics.compute(840.dp, 740.dp, hinge = hinge)

        assertEquals(LayoutMode.TABLETOP_HINGE, m.mode)
        assertEquals(360.dp, m.hingePrimaryPaneExtent)
        assertTrue(m.boardSize + m.outerPadding * 2 <= 360.dp)
    }

    @Test
    fun extremeSmallViewport_enablesScrollFallbackWithoutHorizontalOverflow() {
        val m = AdaptiveLayoutMetrics.compute(320.dp, 340.dp)
        assertEquals(LayoutMode.STACKED, m.mode)
        assertTrue(m.needsScrollFallback)
        assertTrue(m.boardSize + m.outerPadding * 2 <= 320.dp)
        assertTrue(m.hudMaxWidth + m.outerPadding * 2 <= 320.dp)
    }

    @Test
    fun compactWide600x340_stacksSideHeaderWithoutOverflow() {
        val m = AdaptiveLayoutMetrics.compute(600.dp, 340.dp)
        assertEquals(LayoutMode.WIDE, m.mode)
        assertTrue(m.isCompactHeight)
        assertEquals(210.dp, m.sidePanelWidth)
        assertTrue(m.stackCompactSideHeader)
        assertTrue(m.boardSize + m.paneGap + m.sidePanelWidth + m.outerPadding * 2 <= 600.dp)
    }

    @Test
    fun asymmetricBookHinge_placesBoardInLargerPaneWithoutOverflowingSmallerPane() {
        val hinge = HingeLayout(HingeOrientation.VERTICAL, startEdgeDp = 200.dp, thicknessDp = 20.dp)
        val m = AdaptiveLayoutMetrics.compute(700.dp, 600.dp, hinge = hinge)

        assertEquals(LayoutMode.BOOK_HINGE, m.mode)
        assertFalse(m.boardInPrimaryPane)
        assertTrue(m.boardSize + m.outerPadding * 2 <= 480.dp)
        assertTrue(m.sidePanelWidth + m.outerPadding * 2 <= 200.dp)
        assertTrue(m.stackCompactSideHeader)
    }
}
