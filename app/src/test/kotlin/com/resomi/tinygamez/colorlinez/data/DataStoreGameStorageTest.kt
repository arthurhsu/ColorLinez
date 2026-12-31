package com.resomi.tinygamez.colorlinez.data

import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import com.resomi.tinygamez.colorlinez.domain.BallColor
import com.resomi.tinygamez.colorlinez.domain.Board
import com.resomi.tinygamez.colorlinez.domain.GridPos
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DataStoreGameStorageTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun load_emptyStoreReturnsNullSnapshotAndDefaults() = runTest {
        val dataStore = PreferenceDataStoreFactory.create(scope = backgroundScope) {
            tempFolder.newFile("empty.preferences_pb")
        }
        val storage = DataStoreGameStorage(dataStore)

        val loaded = storage.load()
        assertNull(loaded.activeGame)
        assertEquals(0, loaded.bestScore)
        assertFalse(loaded.isMuted)
    }

    @Test
    fun saveAndLoad_roundTripsActiveGameBestScoreAndMuteState() = runTest {
        val dataStore = PreferenceDataStoreFactory.create(scope = backgroundScope) {
            tempFolder.newFile("roundtrip.preferences_pb")
        }
        val storage = DataStoreGameStorage(dataStore)
        val board = Board.EMPTY.withCells(
            mapOf(
                GridPos(0, 0) to BallColor.RED,
                GridPos(4, 4) to BallColor.BROWN,
                GridPos(8, 8) to BallColor.CYAN,
            ),
        )
        val snapshot = ActiveGameSnapshot(
            board = board,
            nextColors = listOf(BallColor.YELLOW, BallColor.MAGENTA, BallColor.GREEN),
            score = 42,
            prevBestBeforeRun = 30,
            isGameOver = false,
        )

        storage.saveActiveGame(snapshot, bestScore = 42)
        storage.saveMuted(true)

        val loaded = storage.load()
        assertEquals(snapshot, loaded.activeGame)
        assertEquals(42, loaded.bestScore)
        assertTrue(loaded.isMuted)
    }

    @Test
    fun load_corruptedBoardPreservesBestScoreAndMutePreference() = runTest {
        val dataStore = PreferenceDataStoreFactory.create(scope = backgroundScope) {
            tempFolder.newFile("corrupt.preferences_pb")
        }
        dataStore.edit { prefs ->
            prefs[DataStoreGameStorage.KEY_BOARD_CELLS] = "invalid-short-string"
            prefs[DataStoreGameStorage.KEY_NEXT_COLORS] = "012"
            prefs[DataStoreGameStorage.KEY_SCORE] = 50
            prefs[DataStoreGameStorage.KEY_BEST_SCORE] = 180
            prefs[DataStoreGameStorage.KEY_IS_MUTED] = true
        }
        val storage = DataStoreGameStorage(dataStore)

        val loaded = storage.load()
        assertNull(loaded.activeGame)
        assertEquals(180, loaded.bestScore)
        assertTrue(loaded.isMuted)
    }

    @Test
    fun load_rejectsAllEmptyBoardAndOutOfRangeColorOrdinal() = runTest {
        val dataStore = PreferenceDataStoreFactory.create(scope = backgroundScope) {
            tempFolder.newFile("empty_board.preferences_pb")
        }
        dataStore.edit { prefs ->
            prefs[DataStoreGameStorage.KEY_BOARD_CELLS] = ".".repeat(Board.CELL_COUNT)
            prefs[DataStoreGameStorage.KEY_NEXT_COLORS] = "012"
            prefs[DataStoreGameStorage.KEY_SCORE] = 0
            prefs[DataStoreGameStorage.KEY_BEST_SCORE] = 90
        }
        val storage = DataStoreGameStorage(dataStore)
        assertNull(storage.load().activeGame)
        assertEquals(90, storage.load().bestScore)

        dataStore.edit { prefs ->
            prefs[DataStoreGameStorage.KEY_BOARD_CELLS] = "9" + ".".repeat(Board.CELL_COUNT - 1)
        }
        assertNull(storage.load().activeGame)
    }

    @Test
    fun load_reconcilesFullBoardGameOverAndBestScoreBounds() = runTest {
        val dataStore = PreferenceDataStoreFactory.create(scope = backgroundScope) {
            tempFolder.newFile("reconcile.preferences_pb")
        }
        val fullBoard = Board(List(Board.CELL_COUNT) { BallColor.entries[it % BallColor.entries.size] })
        dataStore.edit { prefs ->
            prefs[DataStoreGameStorage.KEY_BOARD_CELLS] = DataStoreGameStorage.encodeBoard(fullBoard)
            prefs[DataStoreGameStorage.KEY_NEXT_COLORS] = "012"
            prefs[DataStoreGameStorage.KEY_SCORE] = 120
            prefs[DataStoreGameStorage.KEY_PREV_BEST] = 500
            prefs[DataStoreGameStorage.KEY_BEST_SCORE] = 80
            prefs[DataStoreGameStorage.KEY_IS_GAME_OVER] = false
        }
        val storage = DataStoreGameStorage(dataStore)

        val loaded = storage.load()
        val activeGame = loaded.activeGame
        assertNotNull(activeGame)
        assertEquals(120, loaded.bestScore)
        assertEquals(120, activeGame!!.prevBestBeforeRun)
        assertTrue(activeGame.isGameOver)
    }

    @Test
    fun saveActiveGame_neverLowersExistingHigherBestScore() = runTest {
        val dataStore = PreferenceDataStoreFactory.create(scope = backgroundScope) {
            tempFolder.newFile("monotonic_best.preferences_pb")
        }
        val storage = DataStoreGameStorage(dataStore)
        val board = Board.EMPTY.withCell(GridPos(0, 0), BallColor.RED)
        val next = listOf(BallColor.RED, BallColor.BLUE, BallColor.GREEN)

        storage.saveActiveGame(
            ActiveGameSnapshot(board, next, score = 200, prevBestBeforeRun = 0, isGameOver = false),
            bestScore = 200,
        )
        storage.saveActiveGame(
            ActiveGameSnapshot(board, next, score = 0, prevBestBeforeRun = 200, isGameOver = false),
            bestScore = 0,
        )

        val loaded = storage.load()
        assertEquals(200, loaded.bestScore)
        assertEquals(0, loaded.activeGame?.score)
    }

    @Test
    fun corruptionHandler_recoversFromCorruptedProtobufFileAndAllowsWrites() = runTest {
        val file = tempFolder.newFile("broken.preferences_pb")
        file.writeBytes(byteArrayOf(0xFF.toByte(), 0x00, 0x7F, 0x42, 0x13))

        val dataStore = PreferenceDataStoreFactory.create(
            corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
            scope = backgroundScope,
        ) { file }
        val storage = DataStoreGameStorage(dataStore)

        val initial = storage.load()
        assertNull(initial.activeGame)
        assertEquals(0, initial.bestScore)

        val board = Board.EMPTY.withCell(GridPos(2, 2), BallColor.CYAN)
        val snapshot = ActiveGameSnapshot(
            board = board,
            nextColors = listOf(BallColor.RED, BallColor.YELLOW, BallColor.BLUE),
            score = 10,
            prevBestBeforeRun = 0,
            isGameOver = false,
        )
        storage.saveActiveGame(snapshot, bestScore = 10)
        assertEquals(snapshot, storage.load().activeGame)
    }
}
