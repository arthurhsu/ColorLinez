package com.resomi.tinygamez.colorlinez.ui.game

import androidx.compose.ui.input.key.Key
import com.resomi.tinygamez.colorlinez.domain.GridPos
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DesktopInputTest {
    @Test
    fun firstDirectionalKeyStartsAtCenterCell() {
        assertEquals(GridPos(4, 4), stepGridPos(null, Key.DirectionUp))
        assertEquals(GridPos(4, 4), stepGridPos(null, Key.W))
        assertEquals(GridPos(4, 4), stepGridPos(null, Key.DirectionRight))
        assertEquals(GridPos(4, 4), stepGridPos(null, Key.D))
    }

    @Test
    fun arrowAndWasdKeysWrapModuloNine() {
        assertEquals(GridPos(8, 0), stepGridPos(GridPos(0, 0), Key.DirectionUp))
        assertEquals(GridPos(8, 0), stepGridPos(GridPos(0, 0), Key.W))
        assertEquals(GridPos(0, 0), stepGridPos(GridPos(8, 0), Key.DirectionDown))
        assertEquals(GridPos(0, 0), stepGridPos(GridPos(8, 0), Key.S))
        assertEquals(GridPos(0, 8), stepGridPos(GridPos(0, 0), Key.DirectionLeft))
        assertEquals(GridPos(0, 8), stepGridPos(GridPos(0, 0), Key.A))
        assertEquals(GridPos(0, 0), stepGridPos(GridPos(0, 8), Key.DirectionRight))
        assertEquals(GridPos(0, 0), stepGridPos(GridPos(0, 8), Key.D))
    }

    @Test
    fun unrelatedKeysReturnNull() {
        assertNull(stepGridPos(GridPos(4, 4), Key.R))
        assertNull(stepGridPos(GridPos(4, 4), Key.M))
        assertNull(stepGridPos(GridPos(4, 4), Key.N))
    }
}
