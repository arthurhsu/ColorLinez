package com.resomi.tinygamez.colorlinez.ui.game

import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import com.resomi.tinygamez.colorlinez.domain.Board
import com.resomi.tinygamez.colorlinez.domain.GridPos

private val DEFAULT_KEYBOARD_FOCUS: GridPos = GridPos(Board.SIZE / 2, Board.SIZE / 2)

/**
 * Pure directional step helper for keyboard board navigation with modulo-9 wrap-around.
 * Starts at the center cell `(4, 4)` when [current] is null.
 */
internal fun stepGridPos(current: GridPos?, key: Key): GridPos? {
    val delta = when (key) {
        Key.DirectionUp, Key.W -> -1 to 0
        Key.DirectionDown, Key.S -> 1 to 0
        Key.DirectionLeft, Key.A -> 0 to -1
        Key.DirectionRight, Key.D -> 0 to 1
        else -> return null
    }
    if (current == null) return DEFAULT_KEYBOARD_FOCUS
    val nextRow = (current.row + delta.first + Board.SIZE) % Board.SIZE
    val nextCol = (current.col + delta.second + Board.SIZE) % Board.SIZE
    return GridPos(nextRow, nextCol)
}

internal fun isExactCtrlOnly(event: KeyEvent): Boolean =
    event.isCtrlPressed && !event.isAltPressed && !event.isMetaPressed && !event.isShiftPressed

internal fun hasNoCommandModifiers(event: KeyEvent): Boolean =
    !event.isCtrlPressed && !event.isAltPressed && !event.isMetaPressed

/**
 * Global keyboard shortcuts attached to the main screen and every modal dialog window:
 * `Ctrl+N` starts a new game; `Ctrl+M` toggles mute. Bare `R` and `M` are intentionally ignored.
 */
fun Modifier.globalGameShortcuts(
    onNewGame: () -> Unit,
    onToggleMute: () -> Unit,
): Modifier = onPreviewKeyEvent { event ->
    if (event.type != KeyEventType.KeyDown || !isExactCtrlOnly(event)) {
        return@onPreviewKeyEvent false
    }
    when (event.key) {
        Key.N -> {
            onNewGame()
            true
        }

        Key.M -> {
            onToggleMute()
            true
        }

        else -> false
    }
}

/** Handles `Escape` key-down dismissal inside dismissible modal dialog windows. */
fun Modifier.dialogEscapeToDismiss(
    onDismissRequest: () -> Unit,
): Modifier = onPreviewKeyEvent { event ->
    if (event.type == KeyEventType.KeyDown && event.key == Key.Escape && hasNoCommandModifiers(event)) {
        onDismissRequest()
        true
    } else {
        false
    }
}

/**
 * Board-scoped keyboard navigation (`Arrow`/`WASD` wrap-around, `Enter`/`Space` activation,
 * `Escape` selection clear) running in `onKeyEvent` so toolbar buttons retain normal focus activation.
 */
fun Modifier.boardKeyboardNavigation(
    keyboardFocusPos: GridPos?,
    hasSelectedBall: Boolean,
    onKeyboardFocusChange: (GridPos?) -> Unit,
    onActivateCell: (GridPos) -> Unit,
    onClearSelection: () -> Unit,
): Modifier = onKeyEvent { event ->
    if (event.type != KeyEventType.KeyDown || !hasNoCommandModifiers(event)) {
        return@onKeyEvent false
    }

    when (event.key) {
        Key.Escape -> {
            if (hasSelectedBall || keyboardFocusPos != null) {
                onClearSelection()
                onKeyboardFocusChange(null)
                true
            } else {
                false
            }
        }

        Key.Enter,
        Key.NumPadEnter,
        Key.Spacebar,
        -> {
            val target = keyboardFocusPos ?: DEFAULT_KEYBOARD_FOCUS
            if (keyboardFocusPos == null) {
                onKeyboardFocusChange(target)
            }
            onActivateCell(target)
            true
        }

        else -> {
            val next = stepGridPos(keyboardFocusPos, event.key)
            if (next != null) {
                onKeyboardFocusChange(next)
                true
            } else {
                false
            }
        }
    }
}
