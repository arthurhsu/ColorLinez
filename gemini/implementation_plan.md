# ColorLinez — Android Implementation Plan

## 1. Scope & Locked Specifications

This plan implements **ColorLinez** (`com.resomi.tinygamez.colorlinez`) matching the approved UI mock ([colorlinez_ui_mock.html](./colorlinez_ui_mock.html)).

### Gameplay Rules
- **Board & Setup:** 9×9 grid (`81` cells). A new game places **5 balls** of random colors on distinct random cells, retrying up to 10 times to avoid an initial 5-in-a-row; if a 5-in-a-row still remains after 10 attempts, one ball's color is deterministically flipped so the opening board always starts with zero qualifying lines.
- **Colors (7 colors, no pattern overlays):** Red, Yellow, Blue, Green, Cyan, Magenta, and Brown, using the high-contrast hue and lightness palette with glossy 3D shading and Fresnel rim.
- **Player Move:** Select any ball and activate any empty cell reachable via an unblocked **4-way orthogonal** shortest path (BFS). Diagonal movement is disallowed.
- **Line Clearing & Extra Turn:** If a move forms any horizontal, vertical, or diagonal line of **5 or more** same-color balls, all qualifying balls clear and the player takes another turn (the computer skips spawning).
- **Combo Scoring:** Qualifying balls of the same color are grouped into 8-connected components; each component of size $n \ge 5$ awards $n \times (n - 3)$ points ($5 \to 10,\; 6 \to 18,\; 7 \to 28,\; 8 \to 40,\; 9 \to 54$). Intersecting same-color lines merge into one component; disjoint qualifying components (same or different colors) score independently.
- **Computer Turn & Lucky Clears:** When a player move produces no line clear, the computer places the **3 previewed colors** (from the HUD **Next** tray, colors only) onto up to $\min(3, \text{emptyCount})$ random free cells, then draws 3 upcoming colors. Any 5+ lines formed by spawned balls clear automatically and award points to the player (`" Lucky!"` floating suffix).
- **Empty-Board Recovery:** If a player clear or lucky clear leaves `0` balls on the board (`emptyCount == 81`), the engine immediately spawns the 3 previewed `nextColors` balls (and draws 3 upcoming colors) so the game never soft-locks.
- **Game Over:** Evaluated *after* lucky-clear resolution. If `0` empty cells remain, the game ends and opens the non-dismissible, single-action Game Over dialog (**"Start a new game"**). When `score > 0 && score > prevBestBeforeRun`, the dialog displays the New High Score celebration (pulsing golden trophy, confetti burst, `"Congratulations!"` headline, and delta subtitle).

### v1 Feature Set & Non-Goals
- **Included in v1:** Local best-score persistence, auto-save and resume of active games and mute state, path-hop/spawn/clear/shake/floating-score animations, synthesized PCM sound effects and platform haptics (shared mute toggle), desktop mouse hover (path dots and blocked-cell cue) and keyboard controls (`Arrow`/`WASD`, `Enter`/`Space`, `Ctrl+N` new game, `Ctrl+M` mute, `Escape`), adaptive layouts across Phones (portrait and landscape), Foldables (including hinge-aware posture handling), Tablets, and resizable Desktop windows.
- **Out of scope for v1:** Undo move, colorblind pattern overlays, board ghost-position previews, 8-way diagonal pathfinding, online leaderboards, and multi-screen settings menus.

---

## 2. Architecture & Repository Map

ColorLinez uses unidirectional data flow (UDF) with manual dependency construction inside `ViewModelProvider.Factory` (avoiding Hilt/Dagger setup for a single-screen app).

```mermaid
flowchart LR
    UI["Compose UI (GameScreen, GameBoard, Dialogs, AdaptiveLayoutMetrics)"] -->|Actions| VM["GameViewModel (StateFlow of GameUiState)"]
    VM -->|Pure Rules| Engine["GameEngine (9×9 BFS, Clears, Scoring)"]
    VM -->|Serialized Save/Load| Storage["GameStorage (Preferences DataStore)"]
    VM -->|Audio Cues| Audio["SoundEffectsPlayer (Pooled Static AudioTrack)"]
    VM -->|UiState + HapticCue Flow| UI
```

### Package & File Plan (`app/src/main/kotlin/com/resomi/tinygamez/colorlinez/`)

| Action | Path | Responsibility |
| --- | --- | --- |
| Create | `domain/GameModels.kt`, `domain/GameEngine.kt` | Pure Kotlin (zero Android imports): `BallColor`, `GridPos`, `Board`, `LineClearGroup`, `InitialGameState`, `MoveResult`, `SpawnResult`, `GameEngine`. |
| Create | `data/GameStorage.kt`, `data/DataStoreGameStorage.kt` | Flat-key Preferences DataStore persistence (`DataStore<Preferences>` injected for JVM tests; top-level `Context.colorLinezDataStore` singleton via `applicationContext`). |
| Create | `audio/SoundEffectsPlayer.kt`, `audio/SynthesizedSoundPlayer.kt` | Pure-Kotlin 16-bit mono PCM synthesizer and reusable pooled `MODE_STATIC` `AudioTrack` player behind a `PcmAudioTrack` factory seam. |
| Create | `ui/game/GameUiState.kt`, `ui/game/GameViewModel.kt` | Turn orchestration, synchronous `isAnimating` guard, animation timings, serialized persistence queue, one-shot `confettiEventId`, `HapticCue` `SharedFlow`, and `onCleared()` audio teardown. |
| Modify | `ui/theme/Color.kt`, `ui/theme/Theme.kt` | Material 3 Light and Dark color schemes matching the approved mock (`dynamicColor = false`). |
| Create | `ui/theme/BoardColors.kt` | `LocalBoardColors` (`CompositionLocalProvider`) and 7-color `OrbPalette` (`hi`, `mid`, `lo`, `rim`). |
| Create | `ui/game/GlossyOrb.kt` | Compose `Canvas` sphere renderer using `Modifier.drawWithCache`, exact CSS-matched radial gradient, specular oval, and rim stroke. |
| Create | `ui/game/AdaptiveLayoutMetrics.kt`, `ui/game/GameBoard.kt`, `ui/game/HudComponents.kt`, `ui/game/GameHaptics.kt` | Responsive layout calculator (including optional `FoldingFeature` hinge bounds), interactive 9×9 board with animations and API-24-safe haptics, and HUD strip/side panel. |
| Create | `ui/game/RulesDialog.kt`, `ui/game/GameOverDialog.kt`, `ui/game/ConfettiOverlay.kt` | Scrollable Rules modal, non-dismissible single-action Game Over dialog with pulsing trophy and Compose `Canvas` confetti burst. |
| Create | `ui/game/GameScreen.kt`, `ui/game/DesktopInput.kt` | Root screen wiring `BoxWithConstraints`, `WindowInfoTracker` folding state, `GameBoard`, `HudComponents`, dialogs, pointer hover previews, and cross-window keyboard shortcuts. |
| Modify | [MainActivity.kt](../app/src/main/kotlin/com/resomi/tinygamez/colorlinez/MainActivity.kt) | Edge-to-edge host constructing `DataStoreGameStorage` and `SynthesizedSoundPlayer` lazily inside `ViewModelProvider.Factory.create()`; calls `viewModel.onAppBackgrounded()` on `ON_STOP` to stop in-flight fanfare without releasing tracks. |
| Modify | [AndroidManifest.xml](../app/src/main/AndroidManifest.xml) | Add `android:resizeableActivity="true"` and `android:configChanges="orientation|screenSize|smallestScreenSize|screenLayout|keyboard|keyboardHidden|navigation"` on `<activity>`; remove misplaced `android:windowSoftInputMode="adjustResize"` from `<application>`. |
| Create | `app/src/main/res/drawable/ic_*.xml` | 5 custom vector drawables: `ic_volume_up`, `ic_volume_off`, `ic_help`, `ic_refresh` (CL 6), and `ic_trophy` (CL 8). |
| Delete | `data/DataRepository.kt`, `Navigation.kt`, `NavigationKeys.kt`, `ui/main/MainScreen.kt`, `ui/main/MainScreenViewModel.kt`, `app/src/test/.../ui/main/MainScreenViewModelTest.kt`, `app/src/androidTest/.../ui/main/MainScreenTest.kt` | Removed in CL 11 along with unused Navigation 3 dependencies/versions and `kotlin-serialization` plugin. |

### Dependencies (`gradle/libs.versions.toml` & `app/build.gradle.kts`)
- **Add in CL 2:** `androidx.datastore:datastore-preferences:1.3.0`. (No JSON serialization library needed; board state uses compact flat preference keys.)
- **Add in CL 6:** `androidx.window:window:1.5.1` (for foldable `FoldingFeature` hinge posture detection).
- **Remove in CL 11:** `androidx-navigation3-runtime`, `androidx-navigation3-ui`, `androidx-lifecycle-viewmodel-navigation3`, `[versions]` keys `nav3Core` and `lifecycleViewmodelNav3`, and the unused `kotlin-serialization` plugin (from `gradle/libs.versions.toml`, root `build.gradle.kts`, and `app/build.gradle.kts`).

---

## 3. Detailed Component Contracts

### 3.1 Domain Engine (`domain/GameModels.kt`, `domain/GameEngine.kt`)
- `enum class BallColor { RED, YELLOW, BLUE, GREEN, CYAN, MAGENTA, BROWN }` (`ordinal` `0..6`).
- `data class GridPos(val row: Int, val col: Int)` (`0..8`, `index = row * 9 + col`).
- `data class Board(val cells: List<BallColor?>)` (`size == 81`; helpers `get(pos)`, `withCell(pos, color)`, `emptyPositions()`, `ballCount`).
- `data class LineClearGroup(val color: BallColor, val positions: List<GridPos>, val points: Int)` — `positions` sorted by `(row, col)`, `points = positions.size * (positions.size - 3)`; returned list sorted by `positions.first()`.
- `data class InitialGameState(val board: Board, val spawnedPositions: Set<GridPos>, val nextColors: List<BallColor>)`.
- `data class MoveResult(val path: List<GridPos>, val boardAfterMove: Board, val clearGroups: List<LineClearGroup>, val boardAfterClear: Board, val totalPoints: Int, val emptyBoardRefillPositions: Set<GridPos>, val boardAfterRefill: Board, val nextColorsAfterRefill: List<BallColor>?)`.
- `data class SpawnResult(val boardAfterSpawn: Board, val spawnedPositions: Set<GridPos>, val nextColors: List<BallColor>, val luckyClearGroups: List<LineClearGroup>, val boardAfterLuckyClears: Board, val totalLuckyPoints: Int, val emptyBoardRefillPositions: Set<GridPos>, val finalBoard: Board, val finalNextColors: List<BallColor>, val isGameOver: Boolean)`.
- `GameEngine` methods:
  - `createInitialState(random: Random = Random.Default): InitialGameState`
  - `findShortestPath(board: Board, from: GridPos, to: GridPos): List<GridPos>?` (4-way orthogonal BFS; returns destination-inclusive steps excluding `from`).
  - `findLineClearGroups(board: Board): List<LineClearGroup>` (4 axes `(0,1), (1,0), (1,1), (1,-1)`, per-color 8-connected components of runs length `>= 5`).
  - `applyPlayerMove(board: Board, from: GridPos, to: GridPos, nextColors: List<BallColor>, random: Random = Random.Default): MoveResult?` (returns `null` if no valid path; triggers 3-ball refill if `boardAfterClear.ballCount == 0`).
  - `applyComputerSpawn(board: Board, incomingColors: List<BallColor>, random: Random = Random.Default): SpawnResult` (places `incomingColors.take(min(3, emptyCount))`, resolves lucky clears, triggers 3-ball refill if `boardAfterLuckyClears.ballCount == 0`, sets `isGameOver = finalBoard.emptyPositions().isEmpty()`).

### 3.2 Persistence (`data/GameStorage.kt`, `data/DataStoreGameStorage.kt`)
- Flat typed Preferences DataStore keys (single source of truth, zero duplicate keys, zero JSON library):
  - `board_cells_v1`: 81-char ASCII string (`'.'` for empty, `'0'..'6'` for `BallColor.ordinal`).
  - `next_colors_v1`: 3-char ASCII string (`'0'..'6'`).
  - `score_v1`: `Int`, `prev_best_v1`: `Int`, `is_game_over_v1`: `Boolean`.
  - `best_score_v1`: `Int` (all-time high score, isolated from active-board validation).
  - `is_muted_v1`: `Boolean` (mute preference, isolated from active-board validation).
- Contracts:
  - `data class ActiveGameSnapshot(val board: Board, val nextColors: List<BallColor>, val score: Int, val prevBestBeforeRun: Int, val isGameOver: Boolean)`
  - `data class LoadedGameState(val activeGame: ActiveGameSnapshot?, val bestScore: Int, val isMuted: Boolean)`
  - `interface GameStorage { suspend fun load(): LoadedGameState; suspend fun saveActiveGame(snapshot: ActiveGameSnapshot, bestScore: Int); suspend fun saveMuted(isMuted: Boolean) }`
- Read validation: rejects missing/wrong-length `board_cells_v1`, invalid characters, all-empty boards (`ballCount == 0`), invalid `next_colors_v1`, or negative `score_v1`; returns `activeGame = null` while preserving `best_score_v1` and `is_muted_v1`. Reconciles `bestScore = maxOf(0, storedBest, activeGame?.score ?: 0)`, `prevBestBeforeRun = storedPrevBest.coerceIn(0, bestScore)`, and `isGameOver = storedGameOver || board.emptyPositions().isEmpty()`.
- Production singleton: top-level `private val Context.colorLinezDataStore by preferencesDataStore(name = "colorlinez_prefs")` accessed via `applicationContext`. Unit tests inject `PreferenceDataStoreFactory.create(scope = backgroundScope) { tempFolder.newFile("test.preferences_pb") }`.

### 3.3 Synthesized Sound Effects (`audio/`)
- `enum class SoundCue { SELECT, HOP, BLOCKED, SPAWN, HIGH_SCORE_FANFARE }` plus `CLEAR(clearedCount: Int)` clamped to 5 tiers (`n = 5..9+`, total `10` static cues).
- Pure-Kotlin 16-bit signed mono PCM generator (`44100 Hz`, linear attack + exponential decay) zero-padded to at least `max(pcmBytes, minBufferBytes)` (even 2-byte alignment) so `AudioTrack` (`MODE_STATIC`, `USAGE_GAME`, `CONTENT_TYPE_SONIFICATION`) never fails `STATE_UNINITIALIZED` on 48 kHz mixers.
- Fixed pool of up to 10 reusable `MODE_STATIC` tracks (~180 KB total PCM) serialized on `Dispatchers.IO.limitedParallelism(1)` and guarded by `AtomicBoolean isReleased`. Replay uses `stop()` → `reloadStaticData()` → `play()` (never `flush()`, which is a no-op on `MODE_STATIC`). All native calls are wrapped in `runCatching` and verify `state == STATE_INITIALIZED`.
- `SoundEffectsPlayer` interface exposes `play(cue)`, `playClear(clearedCount)`, `setMuted(muted)`, `cancelAll()`, and `release()`. A thin `PcmAudioTrack` factory interface lets CL 3 JVM unit tests verify buffer generation, mute suppression, cancellation, and release without Android framework mocks.
- Lifecycle: `SynthesizedSoundPlayer` is constructed lazily inside `ViewModelProvider.Factory.create()`, stopped non-destructively via `viewModel.onAppBackgrounded()` (`soundPlayer.cancelAll()`) on Activity `ON_STOP`, and released exclusively in `GameViewModel.onCleared()`.

### 3.4 ViewModel & Concurrency (`ui/game/GameUiState.kt`, `ui/game/GameViewModel.kt`)
- `GameUiState` (game state only; UI-local `isRulesDialogOpen`, `keyboardFocusPos`, `hoverPath`, and `hoverBlockedPos` stay in Compose UI):
  - `board`, `nextColors`, `score`, `bestScore`, `prevBestBeforeRun`, `selectedPos`, `spawningPositions`, `clearingPositions`, `shakingPos`, `floatingScore` (`GridPos` + `text`), `statusMessage`, `isAnimating`, `isGameOver`, `confettiEventId: Long?` (one-shot consumable celebration trigger), `isMuted`, `isLoaded`.
  - Computed property: `val isNewBest: Boolean get() = score > 0 && score > prevBestBeforeRun`.
- `enum class HapticCue { SELECT, BLOCKED, CLEAR, HIGH_SCORE }` emitted over `MutableSharedFlow<HapticCue>(extraBufferCapacity = 8, onBufferOverflow = BufferOverflow.DROP_OLDEST)`.
- Concurrency invariants:
  - Actions on the board are ignored until `isLoaded == true` (while `isLoaded == false`, `GameScreen` renders an empty themed surface without flashing a random board).
  - `onCellActivated` sets `isAnimating = true` synchronously on the Main thread before launching `turnJob` tagged with `sessionId` so same-frame rapid taps cannot race.
  - Logical turn outcomes (`applyPlayerMove` / `applyComputerSpawn`) are persisted immediately via a single sequential persistence `Mutex` tagged with `sessionId` (stale writes from cancelled turns are dropped; mid-hop coordinates are never persisted).
  - `startNewGame()` increments `sessionId`, cancels `turnJob` and transient timers, calls `soundPlayer.cancelAll()`, resets board with initial 5-ball spawn animation, clears `isGameOver` and `confettiEventId`, and persists immediately.
  - `toggleMute()` (when `isLoaded == true`) works regardless of `isAnimating` or `isGameOver`, updates `soundPlayer.setMuted`, and persists via `saveMuted`.
  - `HIGH_SCORE_FANFARE` and `confettiEventId` fire once inside `GameViewModel` on live transition into `isGameOver && isNewBest`; cold resume on `isGameOver == true` shows the Game Over dialog with `confettiEventId = null` and no fanfare replay.
- `AnimationTimings` constructor parameter defaults to production timings (`hopStepMs = clamp(260 / path.size, 24, 58)`, `preSpawnPauseMs = 80`, `clearMs = 290`, `spawnMs = 270`, `shakeMs = 250`, `floatScoreMs = 950`) and `AnimationTimings.Instant` (`0L`) in tests.

### 3.5 Theme, Glossy Orbs, Adaptive UI, Desktop Input & Dialogs
- **Material 3 Tokens (`Color.kt`, `Theme.kt`, `BoardColors.kt`, `dynamicColor = false`):**
  - **Light:** `background = #F6F7FB`, `surface = #FFFFFF`, `surfaceVariant = #EAECEF`, `surfaceContainer = #EEF1F6`, `onSurface = #1A1C22`, `onSurfaceVariant = #555D6E`, `primary = #2D5BE3`, `primaryContainer = #DCE5FF`, `onPrimary = #FFFFFF`, `onPrimaryContainer = #0D266B`, `outline = #C6CFDD`, `scrim = #850F172A`; `BoardColors`: `boardFrame = #DCE2EC`, `cellBg = #F8F9FC`, `cellAlt = #F2F4F9`, `cellBorder = #D5DCE7`, `cellHover = #E3ECF9`, `cellBlocked = #FBE9E7`, `goldBg = #FFF3CD`, `goldFg = #7A4F01`, `goldRing = #59F59E0B`, `orbRim = #2E0F172A`, `kbFocusRing = #111827`.
  - **Dark:** `background = #111318`, `surface = #191C24`, `surfaceVariant = #252A36`, `surfaceContainer = #1E222D`, `onSurface = #ECEDF4`, `onSurfaceVariant = #9BA3B7`, `primary = #8AB4F8`, `primaryContainer = #1E335C`, `onPrimary = #0B1B3B`, `onPrimaryContainer = #D8E6FF`, `outline = #384155`, `scrim = #BD05080F`; `BoardColors`: `boardFrame = #272D3B`, `cellBg = #1A1F2B`, `cellAlt = #1F2533`, `cellBorder = #2E3648`, `cellHover = #28344E`, `cellBlocked = #382128`, `goldBg = #3D2E0A`, `goldFg = #FDE047`, `goldRing = #61FACC15`, `orbRim = #42FFFFFF`, `kbFocusRing = #FFFFFF`.
  - **7 Orb Palettes (`hi / mid / lo / rim`):** Red (`#FFB3B3 / #F42A2A / #9A0814 / #C61C24`), Yellow (`#FFFDF0 / #FFD426 / #B88900 / #CFA000`), Blue (`#90B8FF / #1E4FD8 / #091E6E / #2A5BE0`), Green (`#D2FFD9 / #2ED857 / #0E7C28 / #22AE44`), Cyan (`#D6FDFF / #00DAF2 / #00738A / #00AEC4`), Magenta (`#FAD0FF / #D93BF5 / #760892 / #A922C4`), Brown (`#EED2B8 / #593115 / #261104 / #7C4D2B`).
- **`GlossyOrb` (`GlossyOrb.kt`):** Uses `Modifier.drawWithCache` to cache `Brush.radialGradient` per `(BallColor, Size)`:
  - Sphere body: `center = Offset(0.31f * d, 0.27f * d)`, `radius = d * 1.0045f` (`hypot(0.69f, 0.73f) * d`), stops `0.00f -> hi`, `0.37f -> mid`, `0.65f -> lo`, `0.79f -> rim`, `1.00f -> rim`.
  - Specular highlight: oval centered at `(0.35f * d, 0.235f * d)`, size `(0.34f * d, 0.21f * d)`, rotated `-28f` deg, radial white alpha `0.88f -> 0f` at `0.75f`.
  - Drop shadow (`alpha = 0.28f`) + `1.dp` theme-aware `orbRim` stroke.
- **Adaptive Resizing (`AdaptiveLayoutMetrics.kt`):** Pure function `compute(maxWidth: Dp, maxHeight: Dp, hinge: HingeLayout? = null)` evaluated inside `BoxWithConstraints` within `safeDrawingPadding()`:
  - **Foldable separating/half-opened hinge:** Vertical hinge (Book posture) splits Board in the larger side pane and HUD in the opposite pane; horizontal hinge (Tabletop posture) places Board in one vertical pane and HUD in the other, keeping the 9×9 board clear of the physical crease.
  - **Stacked mode** (`maxWidth < 600.dp`, or near-square when `maxWidth <= maxHeight * 1.15f && wide.boardSize < stacked.boardSize * 0.92f`): `48.dp` top bar (`IconButton` touch targets) → 3-column HUD strip (Score | Next 3 | Best, `maxLines = 1` with ellipsis/auto-fit for `fontScale = 2.0x`) → centered square 9×9 board (`min(availW, availH)`) with checkerboard alternation `(row + col) % 2 == 1` → status + `X free` footer. Adds outer `verticalScroll` fallback on extreme short windows (`availH < 180.dp`).
  - **Wide mode:** On compact heights (`maxHeight < 500.dp`, e.g., `844×390`), merges compact title + 3 `48.dp` `IconButton`s into a `244.dp` side panel (stacking title above icons if `sideW < 236.dp`) so the board uses full vertical height without truncating `"ColorLinez"`. On taller wide screens, renders top bar + side-by-side Board and scrollable Side HUD panel (with bottom `"Start a new game"` pill when `!isCompactHeight && boardSize >= 360.dp` and Desktop Controls card when `maxWidth >= 1100.dp && maxHeight >= 620.dp`).
- **Platform Haptics (`GameHaptics.kt`):** Collected from `GameViewModel.hapticCues` in `GameScreen` using `LocalView.current.performHapticFeedback(...)` gated on `!uiState.isMuted`: `SELECT -> CLOCK_TICK`, `BLOCKED -> if (API >= 30) REJECT else LONG_PRESS`, `CLEAR / HIGH_SCORE -> if (API >= 30) CONFIRM else CONTEXT_CLICK`.
- **Desktop Pointer & Cross-Window Keyboard (`DesktopInput.kt`):**
  - Hover state (`hoveredPos`) lives in `GameBoard` via `PointerEventType.Enter` / `Exit`; reachable shortest path (`remember(board, selectedPos, hoveredPos)`) draws primary dots, while unreachable empty cells show `cellBlocked` tint and API 24+ `PointerIcon(android.view.PointerIcon.getSystemIcon(context, android.view.PointerIcon.TYPE_NO_DROP))`.
  - Reusable `Modifier.globalGameShortcuts(onNewGame, onToggleMute)` (`onPreviewKeyEvent` on `KeyDown`, exact `isCtrlPressed && !isAltPressed && !isMetaPressed && !isShiftPressed` for `Key.N` and `Key.M`) is attached to `GameScreen` **and** to the root content inside `RulesDialog` and `GameOverDialog` so shortcuts work even in Compose's separate dialog `Window`; the `onNewGame` callback clears UI-local `isRulesDialogOpen = false` before invoking `viewModel.startNewGame()`.
  - Board container holds a `FocusRequester` + `.focusable()` requested on launch and when `RulesDialog` closes. `Arrow` / `WASD` wraps modulo 9 from `(4, 4)` (updating path preview); `Enter` / `Space` runs in `onKeyEvent` on the board so top-bar `IconButton`s keep normal focus activation; `Escape` closes `RulesDialog` or clears board selection (never dismisses `GameOverDialog`).
- **Dialogs (`RulesDialog.kt`, `GameOverDialog.kt`, `ConfettiOverlay.kt`):**
  - Both dialogs cap card width and wrap body content in `verticalScroll` for compact landscape heights (`844×390`).
  - `GameOverDialog` uses `DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)`, renders **only one CTA button (`"Start a new game"`)** with initial `FocusRequester`, and when `uiState.isNewBest`: shows pulsing golden `ic_trophy`, `"★ NEW HIGH SCORE ★"` badge, `"Congratulations!"` headline, subtitle `"You set a new high score — +$delta above your previous best!"` when `prevBestBeforeRun > 0 && delta > 0` else `"Amazing run! You set a brand new high score!"`, and runs a 34-piece Compose `Canvas` confetti burst (6 bright ball `mid` colors + `#FFFFFF`, excluding Brown) once per `confettiEventId`. Normal Game Over displays `"Game Over"` and `"The board is completely full."`.
- **Stable `testTag` Contract:** `board_surface`, `cell_${row}_${col}`, `hud_score`, `hud_best`, `hud_next`, `hud_status`, `hud_free`, `btn_mute`, `btn_rules`, `btn_restart`, `dialog_rules`, `dialog_game_over`, `btn_game_over_new_game`.

---

## 4. GitHub PR Workflow & Atomic 12-CL Chain

### Repository Sync & Review Protocol
- **Remote:** `origin` → `https://github.com/arthurhsu/ColorLinez.git` via `gh` CLI.
- **Completed Prerequisites on `main`:**
  - Baseline scaffold commit (`5b78878`) pushed to `origin/main`.
  - GitHub Actions workflow ([.github/workflows/ci.yml](../.github/workflows/ci.yml)) merged via PR #1, with `main` branch protection enforcing pull requests, linear history, and the required **`Build and Test`** check (`app_id: 15368`, `strict: true`).
- **Per-CL Review & Merge Gate:**
  1. Branch from latest `main` (`git checkout -b <branch>`).
  2. Implement the single intention of that CL plus its tests.
  3. Run the CL's verification commands (every CL runs `./gradlew assembleDebug testDebugUnitTest compileDebugAndroidTestKotlin`).
  4. Run the **mandatory EGM review loop** on the CL diff and tests until **0 P0 / 0 P1** findings remain.
  5. Commit with exact title and single-paragraph description (`≤ 100 words`, wrapped to `≤ 80` characters per line on every line), push branch, and open a GitHub PR via `gh pr create --base main --title "<title>" --body "<description>"`.
  6. Confirm **`Build and Test`** passes on GitHub Actions, then pause for user PR review and merge into `main` before starting the next CL.

### Atomic CL Chain (12 Single-Intention PRs)

| # | Branch | Draft CL / PR Title | Draft PR Description (≤ 100 words) | Files (A = Add, M = Modify, D = Delete) | Verification |
| --- | --- | --- | --- | --- | --- |
| **1** | `cl1-game-engine` | `Add pure Kotlin ColorLinez game engine` | Implements the ColorLinez 9×9 board model, 4-way orthogonal BFS shortest-path finder, 5+ horizontal/vertical/diagonal line detection grouped by 8-connected color components, quadratic `n * (n - 3)` scoring, 3-ball spawning with lucky-clear resolution, empty-board refill recovery, and game-over detection, with deterministic unit tests. | **A:** `domain/GameModels.kt`, `domain/GameEngine.kt`, `test/.../domain/GameEngineTest.kt` | `./gradlew assembleDebug testDebugUnitTest compileDebugAndroidTestKotlin` |
| **2** | `cl2-persistence` | `Add DataStore persistence for game state and scores` | Adds Preferences DataStore (`1.3.0`) and implements `GameStorage` using flat typed keys for the 81-cell board string, upcoming colors, score, previous best, game-over flag, all-time best score, and mute preference. Isolates best score and mute keys from corrupted board snapshots and injects `DataStore<Preferences>` for JVM unit tests. | **M:** `gradle/libs.versions.toml`, `app/build.gradle.kts` **A:** `data/GameStorage.kt`, `data/DataStoreGameStorage.kt`, `test/.../data/DataStoreGameStorageTest.kt` | `./gradlew assembleDebug testDebugUnitTest compileDebugAndroidTestKotlin` |
| **3** | `cl3-sound-effects` | `Add synthesized PCM sound effects player` | Implements a 16-bit mono PCM tone synthesizer and pooled `MODE_STATIC` `AudioTrack` player for selection, hop, blocked, pitch-scaled clear, spawn, and high-score fanfare cues. Serializes playback on a single-threaded dispatcher with `minBufferSize` padding, mute suppression, immediate cancellation, and lifecycle release, verified via injectable track-factory JVM unit tests. | **A:** `audio/SoundEffectsPlayer.kt`, `audio/SynthesizedSoundPlayer.kt`, `test/.../audio/SynthesizedSoundPlayerTest.kt` | `./gradlew assembleDebug testDebugUnitTest compileDebugAndroidTestKotlin` |
| **4** | `cl4-game-viewmodel` | `Add GameViewModel for turn flow and auto-save` | Introduces `GameUiState` and `GameViewModel` to orchestrate ball selection, stepped path-hop animations, line-clear bursts, computer 3-ball spawns, lucky clears, empty-board refills, floating scores, serialized auto-save/resume, one-shot high-score celebration triggers, haptic cue emissions, and `onCleared` audio teardown. Guards animations with a monotonic session token, verified with coroutine unit tests. | **A:** `ui/game/GameUiState.kt`, `ui/game/GameViewModel.kt`, `test/.../ui/game/GameViewModelTest.kt` | `./gradlew assembleDebug testDebugUnitTest compileDebugAndroidTestKotlin` |
| **5** | `cl5-theme-orbs` | `Add Material 3 board theme and GlossyOrb renderer` | Updates the Material 3 Light and Dark color schemes to match the approved ColorLinez palette, introduces `LocalBoardColors` and the 7-color `OrbPalette`, and implements the `GlossyOrb` Compose Canvas renderer with cached radial gradients, specular highlights, and Fresnel rim strokes. Includes Light and Dark Compose previews. | **M:** `ui/theme/Color.kt`, `ui/theme/Theme.kt` **A:** `ui/theme/BoardColors.kt`, `ui/game/GlossyOrb.kt` | `./gradlew assembleDebug testDebugUnitTest compileDebugAndroidTestKotlin` + `android preview render` (`GlossyOrbPaletteLightPreview`, `GlossyOrbPaletteDarkPreview`) |
| **6** | `cl6-board-hud` | `Add adaptive layout metrics, interactive board, and HUD` | Adds Jetpack WindowManager (`1.5.1`) and implements `AdaptiveLayoutMetrics` (with foldable hinge awareness and unit tests), the animated 9×9 `GameBoard`, API-24-safe `GameHaptics`, stacked and wide `HudComponents`, and four toolbar vector icons. Includes Compose previews for Phone Portrait, Phone Landscape, Foldable, Tablet, and Desktop viewports. | **M:** `gradle/libs.versions.toml`, `app/build.gradle.kts` **A:** `ui/game/AdaptiveLayoutMetrics.kt`, `ui/game/GameBoard.kt`, `ui/game/HudComponents.kt`, `ui/game/GameHaptics.kt`, `res/drawable/ic_{volume_up,volume_off,help,refresh}.xml`, `test/.../ui/game/AdaptiveLayoutMetricsTest.kt` | `./gradlew assembleDebug testDebugUnitTest compileDebugAndroidTestKotlin` + `android preview render` (5 form-factor previews) |
| **7** | `cl7-rules-dialog` | `Add scrollable Rules and Scoring dialog` | Implements the Material 3 `RulesDialog` composable presenting gameplay rules, the quadratic `n * (n - 3)` scoring table, and desktop keyboard shortcut instructions inside a compact-height scrollable container with accessible close controls and Light/Dark Compose previews. | **A:** `ui/game/RulesDialog.kt` | `./gradlew assembleDebug testDebugUnitTest compileDebugAndroidTestKotlin` + `android preview render` (`RulesDialogLightPreview`, `RulesDialogCompactLandscapePreview`) |
| **8** | `cl8-game-over-dialog` | `Add single-action Game Over dialog and celebration` | Implements the non-dismissible `GameOverDialog` with a single "Start a new game" button and initial keyboard focus, plus `ConfettiOverlay` and `ic_trophy`. When a new high score is achieved, it displays the pulsing trophy, congratulatory delta subtitle, and 34-piece Compose Canvas confetti burst, with Light and Dark previews. | **A:** `ui/game/GameOverDialog.kt`, `ui/game/ConfettiOverlay.kt`, `res/drawable/ic_trophy.xml` | `./gradlew assembleDebug testDebugUnitTest compileDebugAndroidTestKotlin` + `android preview render` (`GameOverNormalPreview`, `GameOverHighScorePreview`) |
| **9** | `cl9-game-screen-wiring` | `Wire ColorLinez GameScreen into MainActivity` | Assembles `GameScreen` connecting `AdaptiveLayoutMetrics`, foldable posture tracking, `GameBoard`, `HudComponents`, `RulesDialog`, `GameOverDialog`, haptics collection, and stable test tags. Wires `MainActivity` with lazy `ViewModelProvider.Factory` construction and singleton DataStore, and updates `AndroidManifest.xml` for resizable windows and live configuration changes. | **A:** `ui/game/GameScreen.kt` **M:** `MainActivity.kt`, `AndroidManifest.xml`, `res/values/strings.xml` | `./gradlew assembleDebug testDebugUnitTest compileDebugAndroidTestKotlin` + `android preview render` (5 `GameScreen` form-factor previews) |
| **10** | `cl10-desktop-input` | `Add desktop pointer hover and keyboard shortcuts` | Adds mouse hover path-dot previews and blocked-cell cursor cues to `GameBoard`, plus focusable `Arrow`/`WASD`, `Enter`/`Space`, and `Escape` board navigation. Attaches reusable `Ctrl+N` (new game) and `Ctrl+M` (mute) shortcut modifiers across `GameScreen`, `RulesDialog`, and `GameOverDialog` windows without hijacking toolbar button activation. | **A:** `ui/game/DesktopInput.kt` **M:** `ui/game/GameBoard.kt`, `ui/game/GameScreen.kt`, `ui/game/RulesDialog.kt`, `ui/game/GameOverDialog.kt` | `./gradlew assembleDebug testDebugUnitTest compileDebugAndroidTestKotlin` |
| **11** | `cl11-cleanup-template` | `Remove unused template screens and Navigation 3 dependencies` | Deletes the seven orphaned project-template source and test files (`DataRepository`, `Navigation`, `NavigationKeys`, `MainScreen`, `MainScreenViewModel`, and their tests) and removes unused Navigation 3 libraries, version catalog entries, and the `kotlin-serialization` plugin from root and app Gradle configuration. | **D:** `data/DataRepository.kt`, `Navigation.kt`, `NavigationKeys.kt`, `ui/main/MainScreen.kt`, `ui/main/MainScreenViewModel.kt`, `test/.../ui/main/MainScreenViewModelTest.kt`, `androidTest/.../ui/main/MainScreenTest.kt` **M:** `gradle/libs.versions.toml`, `build.gradle.kts`, `app/build.gradle.kts` | `./gradlew assembleDebug testDebugUnitTest compileDebugAndroidTestKotlin` |
| **12** | `cl12-adaptive-ui-tests` | `Add Compose UI tests for gameplay and adaptive layouts` | Adds deterministic instrumented Compose UI tests using a fake storage, seeded `Random`, and `DeviceConfigurationOverride.ForcedSize` to verify ball movement, Rules and Game Over dialogs, `Ctrl+N`/`Ctrl+M` shortcuts, and non-clipping square board layout invariants across Phone Portrait, Phone Landscape, Foldable, Tablet, and Desktop sizes, plus a `MainActivity` smoke test. | **A:** `androidTest/.../ui/game/GameScreenTest.kt`, `androidTest/.../ui/game/AdaptiveLayoutUiTest.kt`, `androidTest/.../MainActivitySmokeTest.kt` | Check `adb devices` (start AVD if needed) + `./gradlew assembleDebug testDebugUnitTest connectedDebugAndroidTest` |

---

## 5. Risks & Mitigations

- **Live window resize or rotation mid-animation:** `MainActivity` handles window-size configuration changes in place, `GameViewModel` retains live state across any recreation, `AdaptiveLayoutMetrics` recomputes from `BoxWithConstraints`, and `GameStorage` auto-save protects against process death.
- **Native `AudioTrack` exhaustion or audio-less emulator failure:** Capping playback at 10 reused `MODE_STATIC` tracks, zero-padding to `minBufferSize`, serializing on `Dispatchers.IO.limitedParallelism(1)`, and wrapping native calls in `runCatching` prevents AudioFlinger errors from disrupting gameplay.
- **CL 12 emulator availability:** Checking `adb devices` and booting a configured AVD via `android emulator start` ensures `connectedDebugAndroidTest` executes reproducibly.
