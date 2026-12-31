package com.resomi.tinygamez.colorlinez.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.resomi.tinygamez.colorlinez.domain.BallColor
import com.resomi.tinygamez.colorlinez.domain.Board
import com.resomi.tinygamez.colorlinez.domain.GameEngine
import java.io.IOException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first

/** Singleton Preferences DataStore bound to application context. */
val Context.colorLinezDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "colorlinez_prefs",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

/**
 * Preferences DataStore implementation of [GameStorage] using flat primitive keys.
 * Dedicated `best_score_v1` and `is_muted_v1` keys stay isolated from active-board corruption.
 */
class DataStoreGameStorage(
    private val dataStore: DataStore<Preferences>,
) : GameStorage {
    override suspend fun load(): LoadedGameState {
        val prefs = dataStore.data
            .catch { error ->
                if (error is IOException) emit(emptyPreferences()) else throw error
            }
            .first()

        val storedBest = (prefs[KEY_BEST_SCORE] ?: 0).coerceAtLeast(0)
        val isMuted = prefs[KEY_IS_MUTED] ?: false

        val board = prefs[KEY_BOARD_CELLS]?.let(::decodeBoard)
        val nextColors = prefs[KEY_NEXT_COLORS]?.let(::decodeNextColors)
        val rawScore = prefs[KEY_SCORE]
        val rawPrevBest = prefs[KEY_PREV_BEST] ?: 0
        val rawGameOver = prefs[KEY_IS_GAME_OVER] ?: false

        val isSnapshotValid =
            board != null &&
                !board.isEmpty &&
                nextColors != null &&
                rawScore != null &&
                rawScore >= 0

        if (!isSnapshotValid) {
            return LoadedGameState(
                activeGame = null,
                bestScore = storedBest,
                isMuted = isMuted,
            )
        }

        val score = rawScore
        val reconciledBest = maxOf(storedBest, score)
        val reconciledPrevBest = rawPrevBest.coerceIn(0, reconciledBest)
        val snapshot = ActiveGameSnapshot(
            board = board,
            nextColors = nextColors,
            score = score,
            prevBestBeforeRun = reconciledPrevBest,
            isGameOver = rawGameOver || board.isFull,
        )
        return LoadedGameState(
            activeGame = snapshot,
            bestScore = reconciledBest,
            isMuted = isMuted,
        )
    }

    override suspend fun saveActiveGame(snapshot: ActiveGameSnapshot, bestScore: Int) {
        val encodedBoard = encodeBoard(snapshot.board)
        val encodedNext = encodeNextColors(snapshot.nextColors)
        dataStore.edit { prefs ->
            val currentBest = (prefs[KEY_BEST_SCORE] ?: 0).coerceAtLeast(0)
            val updatedBest = maxOf(currentBest, bestScore.coerceAtLeast(0), snapshot.score)
            prefs[KEY_BOARD_CELLS] = encodedBoard
            prefs[KEY_NEXT_COLORS] = encodedNext
            prefs[KEY_SCORE] = snapshot.score
            prefs[KEY_PREV_BEST] = snapshot.prevBestBeforeRun.coerceIn(0, updatedBest)
            prefs[KEY_IS_GAME_OVER] = snapshot.isGameOver || snapshot.board.isFull
            prefs[KEY_BEST_SCORE] = updatedBest
        }
    }

    override suspend fun saveMuted(isMuted: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_IS_MUTED] = isMuted
        }
    }

    internal companion object {
        private const val EMPTY_CHAR: Char = '.'

        val KEY_BOARD_CELLS = stringPreferencesKey("board_cells_v1")
        val KEY_NEXT_COLORS = stringPreferencesKey("next_colors_v1")
        val KEY_SCORE = intPreferencesKey("score_v1")
        val KEY_PREV_BEST = intPreferencesKey("prev_best_v1")
        val KEY_IS_GAME_OVER = booleanPreferencesKey("is_game_over_v1")
        val KEY_BEST_SCORE = intPreferencesKey("best_score_v1")
        val KEY_IS_MUTED = booleanPreferencesKey("is_muted_v1")

        fun encodeBoard(board: Board): String = buildString(Board.CELL_COUNT) {
            for (cell in board.cells) {
                append(cell?.ordinal?.digitToChar() ?: EMPTY_CHAR)
            }
        }

        fun decodeBoard(encoded: String): Board? {
            if (encoded.length != Board.CELL_COUNT) return null
            val colors = BallColor.entries
            val cells = ArrayList<BallColor?>(Board.CELL_COUNT)
            for (ch in encoded) {
                if (ch == EMPTY_CHAR) {
                    cells.add(null)
                } else if (ch in '0'..'6') {
                    cells.add(colors[ch - '0'])
                } else {
                    return null
                }
            }
            return Board(cells)
        }

        fun encodeNextColors(colors: List<BallColor>): String = buildString(colors.size) {
            for (color in colors) {
                append(color.ordinal.digitToChar())
            }
        }

        fun decodeNextColors(encoded: String): List<BallColor>? {
            if (encoded.length != GameEngine.SPAWN_COUNT) return null
            val colors = BallColor.entries
            return List(encoded.length) { index ->
                val ch = encoded[index]
                if (ch !in '0'..'6') return null
                colors[ch - '0']
            }
        }
    }
}
