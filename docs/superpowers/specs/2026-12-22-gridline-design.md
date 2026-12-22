# Gridline — Design Document

**Date:** 2026-12-22
**Status:** Approved
**Workspace:** `/Users/manojvignesh/Documents/code/Gridline`

---

## 1. Intent & Why

**Gridline** is a clean, distraction-free, ad-free mobile Sudoku app built Android-first with iOS planned later. It serves players who want crisp daily play, reproducible seed-based puzzles that never repeat and can be shared with friends on another device, and simple local stats and completion history for tracking solve times—without accounts, ads, or social clutter.

---

## 2. Goals, Non-Goals & Anti-Goals

### Goals
- Smooth, ergonomic one-handed portrait Sudoku play across Easy, Medium, and Hard difficulties.
- Deterministic, version-stable, seed-based puzzle generation so any seed produces the exact same board on Android and (later) iOS.
- Local tracking of seen/played seeds so **New Game** never repeats a puzzle.
- Simple local stats (completed count, best time, average time) and completion history (difficulty, seed, time, date, hints/mistakes used).
- Complete in-game assists: Normal/Candidate input mode, smart auto-remove candidates, Undo/Redo, configurable highlighting (row, column, 3×3 box, identical digits), Auto-check, 4-scope Manual Check (Cell, Row, Column, Box), logical Hint (highlighting the next solvable empty square), Pause, auto-save/resume, haptics, and completion chime.
- Plain seed-code sharing (native share sheet + Copy) and manual seed entry to load the same puzzle on another device.
- Full Light and true-black `#000000` AMOLED Dark theme parity following the approved **Gridline** Stitch design system.

### Non-Goals
- No accounts, authentication, profiles, or cloud sync.
- No ads, subscriptions, currencies, leaderboards, or multiplayer.
- No hosted backend, web app, or link sharing (`https://gridline.app/...` deep links are explicitly deferred out of v1).
- No **Explain hint** walkthrough or **Reveal** actions (Reveal Cell / Row / Column / Box) in v1—deferred to a future update (the logical solver is already structured so Explain hint can attach technique reasoning later without rewriting the engine).
- No move-by-move game replay scrubber, external CSV/JSON export, or heavy analytics charts.
- No daily calendar streak system.

### Anti-Goals (Failure Modes to Avoid)
- **Non-deterministic seeds:** Relying on platform RNGs or mutating an existing generator version breaks cross-device reproducibility.
- **Unfair/ambiguous boards:** Puzzles with zero or multiple solutions, or puzzles graded randomly instead of logically.
- **Silent answer leaks:** Auto-removing candidates *only* on correct digits when Auto-check is OFF would leak correctness behind the player's back.
- **Clutter or noisy gamification:** Excessive chrome, hype copy, or overlapping icons that obscure candidate digits (e.g., overlapping candidate `3` in the top-right cell corner).
- **Visible board during Pause:** A translucent pause overlay that still lets the player study the grid defeats pausing the timer.

---

## 3. Constraints

- **Platform:** Android-first mobile portrait (`390dp` baseline, tested down to `360dp` narrow Android phones up to `430dp`), architected for future iOS enablement.
- **Existing toolchain on dev machine:** Java 21 (`openjdk@21`), Android SDK (`adb` available), Node 26, and Xcode (`xcodebuild` available). Flutter/Dart are not installed.
- **Offline-first:** Zero network permissions or backend dependencies required in v1.
- **Touch targets & legibility:** Compact visual controls (`36–40dp` icon buttons, Copy button, Theme tabs) must expose at least `48×48dp` minimum hit areas. All timers, seed codes, and board digits use `tabular-nums`.
- **Intentional UX decisions:**
  - Keep the compact `#` Enter Seed trigger button on the Home screen.
  - Keep the seed code hidden from the Game Screen top bar (revealed inside the Share dialog).
  - Keep the seed code inside the Stats & History row action dialog rather than inline on every row.
- **Design reference:** Stitch project `Gridline Sudoku App` (`5083072325802318350`), 15 screens + design system. Note: omit the puzzle-link row from the Share Puzzle popup in v1 (seed code + message only).

---

## 4. Approaches Considered

| Approach | Summary | Trade-offs | Outcome |
|---|---|---|---|
| **Compose Multiplatform (Kotlin Multiplatform)** | Shared Kotlin UI + pure Kotlin Sudoku engine across Android (native Jetpack Compose) and future iOS (Skia/Metal), with 3 tiny `expect`/`actual` platform hooks. | Slightly slower first Gradle build and no Expo Go QR preview on iPhone (uses Xcode Simulator/device later). Best 1:1 fit for the Material 3 design tokens, exact `1.dp`/`2.dp` grid hairlines, AMOLED theme, and Android-first experience. | **Selected** |
| **React Native + Expo (TypeScript)** | Shared TypeScript UI + engine using existing Node toolchain, native Android/iOS views, Expo Go previewing. | Larger plugin ecosystem and fast JS reload, but adds a JS layer not needed for an offline grid app; Node 26 compatibility check required; slightly more mapping from Material 3 design tokens. | Not selected |
| **Capacitor + React / Vite** | Web UI wrapped in Android/iOS WebView shells. | Fastest browser previews, but WebView rendering requires extra polish for native haptics, back gesture, safe areas, and crisp mobile feel. | Not selected |
| **Flutter (Dart)** | Single Dart codebase compiled to native UI. | Strong canvas rendering, but Flutter/Dart SDK is not installed on the machine. | Not selected |

**Why Compose Multiplatform was chosen:** The approved Stitch design system already uses Material 3 color roles (`primary`, `primaryContainer`, `tertiaryContainer`, `errorContainer`, `surfaceContainerHigh`), tonal layering, crisp grid borders, and standard switches/tabs/dialogs. Compose Multiplatform matches that design directly, delivers true native Android performance today, shares 100% of UI and deterministic puzzle logic with iOS later, and uses the already-installed Java 21 / Android SDK / Xcode toolchain.

---

## 5. Architecture & Technical Design

### 5.1 Project Structure
Single KMP Gradle module (`composeApp`) targeting Android now, organized so `iosMain` + an `iosApp` Xcode wrapper can be enabled later without restructuring:

```text
composeApp/src/
  commonMain/kotlin/com/gridline/app/
    engine/        # Pure Kotlin deterministic PRNG, seed codec, generator, solver, grader, hint finder
    domain/        # Game models, reducer/state rules, undo/redo, stats aggregation
    data/          # Repositories + kotlinx.serialization persistence models
    platform/      # expect declarations: PlatformStorage, PlatformSharer, PlatformSoundPlayer
    theme/         # Gridline ColorScheme (Light & AMOLED Dark), Typography, Shapes, Spacing
    ui/
      home/        # Home / Start (Resume + Empty), Enter Seed dialog, Replace Game dialog
      game/        # Game Screen, SudokuBoard, Keypad, UtilityRow, Pause, Check, Share, Hint/Check toasts, Complete modal
      stats/       # Stats & History screen, row action dialog
      settings/    # Settings screen
      components/  # Tactile buttons, pill tabs, cards, switches
    App.kt         # Navigation & top-level state host
  commonMain/composeResources/
    font/          # Manrope, Commissioner, Red Hat Mono (TTF/OTF)
    files/         # Completion chime audio asset (or raw resource per platform)
  commonTest/kotlin/com/gridline/app/
    engine/        # Determinism, unique solution, grading, hint, seed codec tests
    domain/        # Auto-remove, auto-check, manual check, undo/redo, stats tests
  androidMain/kotlin/com/gridline/app/
    MainActivity.kt
    platform/      # actual PlatformStorage, PlatformSharer, PlatformSoundPlayer
```

*Builder's note (our call):* Use a lightweight in-house navigation state machine (4 routes: `Home`, `Game`, `Stats`, `Settings`) rather than pulling in a heavy navigation library, since there are only 4 screens and modals live inside screen state.

### 5.2 Deterministic Sudoku Engine (`commonMain/engine/`)
All engine logic is pure Kotlin with explicit 32/64-bit integer arithmetic (`Long` / `Int`), **no `kotlin.random.Random`**, **no floating-point randomness**, and **no platform APIs**:

- **Seed Format (v1):** `<Prefix>-<6 chars>`, where `<Prefix>` is `E` (Easy), `M` (Medium), or `H` (Hard), and the 6 characters are uppercase Base32-like characters (e.g. `E-4M9K2P`, `M-8Q3X7T`, `H-7K2M9Q`).
  - *Our call:* Use a fixed 32-character alphabet omitting visually ambiguous characters (`0`, `1`, `I`, `O`: `23456789ABCDEFGHJKLMNPQRSTUVWXYZ`) for newly generated seeds, giving $32^6 = 1,073,741,824$ seeds per difficulty. Input validation accepts trimmed, auto-uppercased `^[EMH]-[A-Z0-9]{6}$` so example seeds like `M-8Q3X7T` remain valid; unrecognized/malformed inputs show an inline validation error.
  - Internally hash/decode the version tag (`v1`), difficulty prefix, and 6-character payload into a 64-bit seed passed to a pure Kotlin **SplitMix64** PRNG.
  - Keep the v1 generator algorithm frozen once shipped; any future generator change must introduce a new version prefix/format rather than mutating v1 output.
- **Board Representation:** `IntArray(81)` (`0` = empty, `1..9` = digit).
- **Generation:**
  1. Generate a valid complete 9×9 solution grid via shuffled backtracking using the seeded PRNG.
  2. Symmetrically or pseudo-randomly remove clues (seeded order) while checking after each removal that the solver finds **at most 1 solution** (stops counting at 2).
  3. Grade the resulting puzzle with the logical solver; accept only if it matches the requested difficulty tier (Easy / Medium / Hard). If a seed's first candidate misses the target tier, deterministically iterate a counter inside the same seeded stream (bounded retries) so the same seed *always* yields the same valid puzzle for that difficulty.
- **Logical Grader & Hint Solver:**
  - *Our call on difficulty tiers (human solving techniques):*
    - **Easy:** Solvable using Naked Singles and Hidden Singles only (higher clue count, ~36–45 givens).
    - **Medium:** Requires Locked Candidates (Pointing/Claiming) and/or Naked/Hidden Pairs (or deeper singles chains, ~30–36 givens).
    - **Hard:** Requires Naked/Hidden Triples, Pairs with Locked Candidates, X-Wing, or harder logical eliminations (still uniquely solvable, ~24–31 givens). If bounded generation takes too long for a given tier, calibrate exact clue/technique thresholds via unit tests so every tier generates quickly (< 250 ms on mobile) and feels noticeably distinct.
  - **Hint Finder:**
    1. First check if any currently placed user `Normal` digit disagrees with the puzzle's unique solution. If so, return `HintResult.BoardHasErrors` (the UI shows the inline warning banner *"Fix an incorrect entry first, or use Check to find it."* and highlights no square).
    2. Otherwise, run the logical solver over the *current* board state—applying any needed implemented eliminations (Naked/Hidden Singles, Locked Candidates, Naked/Hidden Pairs/Triples, X-Wing) internally to find the next empty cell that reduces to a single—and return `HintResult.HighlightCell(index)` (without revealing the digit).
    3. *Fallback (our call):* If a rare valid non-error board ever stalls beyond the implemented elimination techniques, return the empty cell with the fewest remaining legal candidates (tie-broken deterministically by lowest index) so Hint never dead-ends.
- **Non-Repeating New Game:** When starting a new puzzle for a difficulty, generate random v1 seeds until one is not present in `seenSeeds` (with safe fallback if somehow exhausted). Store the seed in `seenSeeds` when the game starts.

### 5.3 Gameplay Rules & State Management

#### Cell Content Types
- **Empty:** No digit, no candidates.
- **Given:** Pre-filled clue (`1..9`), immutable. Tapping selects it (highlighting identical digits and peers).
- **Normal:** User-entered committed digit (`1..9`). Editable and erasable.
- **Candidate:** Subset of `1..9` stored as a 9-bit bitmask (`Int`) per cell; only displayed when cell has no Normal/Given digit.

#### Visual Highlight Precedence (top wins when overlapping)
1. **Error:** Flagged wrong `Normal` digit — `errorContainer` fill + small dot in top-right corner. If also **Selected**, renders an inset floating `2.dp` `primary` border frame around the cell.
2. **Hint:** `tertiaryContainer` warm amber fill (`#FFEDE3` light / `#6E3900` dark) — **no corner icon** so candidate `3` in the top-right slot is never overlapped. If also **Selected**, renders the same inset floating `2.dp` `primary` border frame over the amber fill so the hint stays visible until filled. *(Our call:* invoking Hint does not force-select the target cell; if it was already selected, selection clears so the amber fill appears immediately. Hint clears when a Normal digit is entered in the hinted cell, or when Undo/Redo/Erase mutates the board; tapping other cells or toggling candidates leaves it visible.)*
3. **Selected:** `primary` fill (`#0037B0`) in Light / `primaryContainer` (`#1D4ED8`) in AMOLED Dark, with `onPrimary` (`#FFFFFF`) / `onPrimaryContainer` (`#EFEFFF`) text.
4. **Identical:** Other cells matching the Selected cell's non-zero digit — `primaryContainer` (`#DCE1FF`) light / `secondaryContainer` (`#263262`) dark. *(Controlled by Highlight Identical Numbers setting.)* Matching digits inside Candidate cells also receive emphasis tint/weight.
5. **Peer:** Cells sharing the Selected cell's **row**, **column**, and/or **3×3 box** — `surfaceContainerHigh` (`#E0E4F0` light / `#1E2230` dark). *(Each axis independently controlled by its setting.)*
6. **Default:** `surfaceContainerLowest` (`#FFFFFF` light / `#000000` AMOLED dark).

#### Selected Given vs Normal Clarity
- Unselected / peer cells: **Given** uses `onSurface` (`22.sp`, weight `700`); **Normal** uses `primary` (`20.sp`, weight `500`).
- Selected / identical cells: both use the high-contrast foreground color for readability, retaining weight + size contrast (`700` / `22.sp` for Given vs `500` / `20.sp` for Normal).

#### Input & Assist Rules
- **Normal mode:** Tapping `n` on an editable cell sets it to `n` (or clears it to `0` if it was already `n`). Clears any `Error` flag on that cell. If `n` matches the cell's previous value or is replaced, recalculate error state if Auto-check is ON.
- **Candidate mode:** Tapping `n` on an empty editable cell toggles bit `n` in its candidate bitmask. No effect on Given cells or cells containing a Normal digit.
- **Erase:** Clears the selected editable cell's Normal digit (and error flag) **or** its candidates. No effect on Given cells.
- **Auto-remove Candidates** *(agreed rule)*:
  - When **Auto-remove Candidates** is ON and the player places a **Normal** digit `d` in cell `(r, c)`:
    - If **Auto-check is ON:** remove candidate `d` from all peer cells (same row, column, 3×3 box) **only when `d` matches the unique solution**.
    - If **Auto-check is OFF:** remove candidate `d` from all peer cells **on any Normal entry** (never silently leaking correctness).
  - When **Auto-remove Candidates** is OFF: never auto-remove candidates.
- **Undo / Redo:** Each mutation pushes a reversible snapshot/delta capturing the cell change, any error flag change, and the exact list of peer candidate bits removed by that move—so undoing a Normal entry restores the removed candidates too. Clear the redo stack on any new mutation.
- **Auto-check Mistakes:** When toggled ON, immediately validates newly placed Normal digits against the solution and marks wrong entries with the `Error` state. *(Our call:* turning Auto-check ON does not wipe existing entries; it evaluates all currently entered Normal digits and flags any wrong ones. Turning Auto-check OFF stops checking future entries immediately while keeping any already-flagged manual/previous errors until edited or cleared.)
- **Manual Check Sheet:** Four actions — **Check Cell**, **Check Row**, **Check Column**, **Check 3×3 Box**.
  - `Check Cell` is disabled if the selected cell is empty or a Given.
  - Compares editable Normal digits in the scope against the solution.
  - Flags any wrong cells with the `Error` state and increments `mistakesCount` for newly flagged wrong entries.
  - If no wrong entries exist in the scope, displays a subtle toast/snackbar (e.g., *"No mistakes in this row."*).
- **Counters** *(our call)*:
  - `hintsUsed`: increments by 1 each time Hint highlights a cell (does not increment when Hint shows the "fix an incorrect entry" warning).
  - `mistakesCount`: increments by 1 each time a distinct wrong placement is flagged by Auto-check or newly flagged by Manual Check.
- **Number Pad Completed-Digit Dimming:** When a digit `1..9` appears 9 times on the board as a Normal/Given entry, subtly dim its keypad key (`opacity = 0.6`).
- **Completion & Full-Board-With-Errors:**
  - *Full board with errors (our call):* When all 81 cells are filled and at least one digit does not match the unique solution (possible when Auto-check is OFF), show the inline non-alarmist banner *"Every cell is filled, but something isn't right. Use Check to find it."* without identifying which cell is wrong. Clears automatically when any cell is edited or erased.
  - When all 81 cells contain digits matching the unique solution:
    1. Stop the timer immediately.
    2. Play the completion chime (if **Sound on Completion** is ON).
    3. Trigger subtle success haptic (if **Haptic Feedback** is ON).
    4. Record the completed entry in history (`isReplay = true` if that seed already has a prior non-replay completion in history). **Replays are excluded from `Completed` count, `Average`, `Best Time`, and `Personal best`.** For non-replays, set `isPersonalBest = true` if the time strictly beats all previous non-replay completions for that difficulty (or is the first for that difficulty).
    5. Clear the active saved game.
    6. Show the **Puzzle Complete** modal (`Puzzle complete`, difficulty badge, optional `Personal best` badge or subtle `Replay` badge, final time, hints/mistakes summary, `Share`, `New Puzzle`, `Back to Home`).
- **Pause, Dialogs & Background Lifecycle:**
  - Tapping the timer/pause button shows an **opaque** full-screen overlay (`background` surface, fully obscuring the 9×9 board) displaying difficulty, elapsed time, and **Resume Puzzle**.
  - *Our call:* Opening **Share** or **Manual Check** pauses the timer while open and auto-resumes on dismiss. Navigating `Game -> Settings` pauses the timer and auto-resumes on return (unless the player had explicitly paused beforehand).
  - When the app moves to the background while playing, automatically pause the timer and persist the active game snapshot. Returning to the Game Screen shows the opaque Pause overlay so the player resumes deliberately.

### 5.4 Local Persistence (`commonMain/data/`)
All data stays on-device using `kotlinx.serialization` JSON persisted through `PlatformStorage` (`SharedPreferences`/app files on Android; `NSUserDefaults`/app files on iOS later). *Our call:* simple JSON files inside app-private storage avoid heavyweight database migration overhead for a compact dataset (settings + 1 active game + history records + seen seeds).

| Store Key | Schema |
|---|---|
| `settings.json` | `highlightRow` (true), `highlightColumn` (true), `highlightBox` (true), `highlightIdentical` (true), `autoCheck` (false), `autoRemoveCandidates` (true), `soundOnCompletion` (true), `hapticFeedback` (true), `themeMode` (`SYSTEM` / `LIGHT` / `DARK`) |
| `active_game.json` | Nullable `ActiveGame`: `seed`, `difficulty`, `userEntries[81]`, `candidates[81]` (bitmasks), `errorFlags[81]`, `elapsedSeconds`, `hintsUsed`, `mistakesCount`, `selectedIndex`, `inputMode` (`NORMAL` / `CANDIDATE`), `hintCellIndex?`, `updatedAtEpochMs`. *(Givens & solution are deterministically regenerated from `seed` on load, keeping storage tiny and verifying determinism.)* |
| `history.json` | `List<CompletedPuzzle>`: `id`, `seed`, `difficulty`, `elapsedSeconds`, `completedAtEpochMs`, `hintsUsed`, `mistakesCount`, `isReplay` (sorted newest first in UI; entries with `isReplay = true` are shown with a subtle `Replay` tag and excluded from `Completed`, `Average`, `Best Time`, and `Personal best`; Enter Seed shows the original non-replay completion time). |
| `seen_seeds.json` | `Set<String>` of all seeds started via New Game or Enter Seed (used to avoid repeats on New Game; Enter Seed / History replay remain allowed). |

*Note:* Undo/redo stack may stay in memory for the current session (not required to survive process death, keeping `active_game.json` small).

### 5.5 Platform Hooks (`expect`/`actual`)
Only 3 small platform interfaces are needed:
1. **`PlatformStorage`:** `read(key): String?`, `write(key, value: String)`, `delete(key)`.
   - Android: app-private `filesDir` atomic write (temp file + rename) so active-game saves never corrupt on crash.
2. **`PlatformSharer`:** `shareText(text: String, title: String)`.
   - Android: `Intent.ACTION_SEND` (`text/plain`) launching the OS share sheet with a message like `"Try this Hard Gridline Sudoku puzzle: H-7K2M9Q"`.
   - The in-app **Share Puzzle** popup also provides a **Copy** button using Compose clipboard APIs (no puzzle link row in v1).
3. **`PlatformSoundPlayer`:** `playCompletionChime()`.
   - Android: `SoundPool` loading a short bundled gentle chime asset (`res/raw` or Compose resource). Cleanly releases resources on dispose.

Haptics use Compose Multiplatform's built-in `LocalHapticFeedback`.

### 5.6 Screens, Design Tokens & Visual Fidelity
Implement directly against the approved Stitch project **Gridline Sudoku App**:
- **Color tokens:**
  - Light: `background`/`surface` `#F7F9FC`, `surfaceContainerLowest` `#FFFFFF`, `surfaceContainerLow` `#F0F2FA`, `surfaceContainer` `#E8ECF6`, `surfaceContainerHigh` `#E0E4F0`, `surfaceContainerHighest` `#D6DBE9`, `onSurface` `#1A1B23`, `onSurfaceVariant` `#434655`, `primary` `#0037B0`, `primaryContainer` `#DCE1FF`, `onPrimaryContainer` `#001551`, `tertiary` `#904D00`, `tertiaryContainer` `#FFEDE3`, `onTertiaryContainer` `#4D2600`, `error` `#BA1A1A`, `errorContainer` `#FFDAD6`, `onErrorContainer` `#690005`, `success` `#146C2E`, `successContainer` `#D7F5DD`, `onSuccessContainer` `#0A3818`, `outline` `#747686`, `outlineVariant` `#C4C5D7`.
  - AMOLED Dark: `background`/`surface`/`surfaceContainerLowest` `#000000`, `surfaceContainerLow` `#0B0C12`, `surfaceContainer` `#141620`, `surfaceContainerHigh` `#1E2230`, `surfaceContainerHighest` `#282C3D`, `onSurface` `#E2E1ED`, `onSurfaceVariant` `#C4C5D7`, `primary` `#B7C4FF`, `onPrimary` `#002682`, `primaryContainer` `#1D4ED8`, `onPrimaryContainer` `#EFEFFF`, `secondaryContainer` `#263262`, `onSecondaryContainer` `#DCE1FF`, `tertiary` `#FFB77D`, `tertiaryContainer` `#6E3900`, `onTertiaryContainer` `#FFDCC3`, `error` `#FFB4AB`, `errorContainer` `#93000A`, `onErrorContainer` `#FFDAD6`, `success` `#7DDC92`, `successContainer` `#14532D`, `onSuccessContainer` `#D7F5DD`, `outline` `#686E85`, `outlineVariant` `#2B2E3D`.
- **Typography:** Bundle **Manrope** (500, 600, 700), **Commissioner** (400, 500, 600), and **Red Hat Mono** (500, 600) in `composeResources/font/`. Use `fontFeatureSettings = "tnum"` on all grid digits, timers, and stats metrics. `grid-candidate` is `9.sp` (line-height `9.sp`, scaling gently if needed on very narrow/wide boards).
- **Shapes & Layout:** `6.dp` board outer corner radius with `2.dp` outer/box divider gaps and `1.dp` cell hairlines; `12.dp` utility buttons; `14.dp` keypad keys with `2.dp` bottom tactile lip in Normal mode and dashed border in Candidate mode; `20.dp` cards/dialogs; `9999.dp` pill segmented tabs. `16.dp` page margins.
- **Motion:** `100ms` ease-out for cell/mode/key state changes; `240ms` enter / `150ms` exit deceleration for dialogs/overlays.
- **Screens:**
  1. **Home / Start:** Brand header + logo, optional **Game in progress** card (`Continue`, progress bar `filledCells / 81`, timer, difficulty badge — hidden in empty state), **New Game** (`Easy`, `Medium`, `Hard`) + compact `#` **Enter Seed** button, bottom nav cards (**Stats & History**, **Settings**).
     - **Enter Seed dialog:** Auto-uppercase trimmed input, inline live feedback (neutral format hint / valid / already completed in `MM:SS` with replay allowed / malformed error).
     - **Replace active game alert:** Shown when starting a new game or loading a seed while an unfinished game exists.
  2. **Game Screen:** Top bar (Back, Difficulty label, tappable Timer+Pause pill, Share, Settings), 9×9 Board, 5-button Utility Row (`Undo`, `Redo`, `Erase`, `Hint`, `Check`), Normal/Candidate pill switcher, 5+4 tactile Number Pad (`1–5`, `6–9`).
     - **Opaque Pause overlay** fully obscuring the board.
     - **Manual Check dialog** (Check Cell / Row / Column / 3×3 Box).
     - **Hint warning banner** (*"Fix an incorrect entry first, or use Check to find it."*) & **Clean Check toast** (*"No mistakes in this row/column/box/cell."*).
     - **Share Puzzle dialog** — **seed code only** (Copy button + OS Share button; omit the link row in v1).
     - **Puzzle Complete modal** (`Puzzle complete`, difficulty badge, optional `Personal best` badge, final time, hints/mistakes summary, `Share`, `New Puzzle`, `Back to Home`).
  3. **Stats & History:** Difficulty filter tabs (`All`, `Easy`, `Medium`, `Hard`), 3 summary cards (`Completed`, `Best Time`, `Average`), scrollable completed puzzle rows (difficulty badge, date, clean solve / hints & mistakes summary, mono time), empty state. Tapping a row opens the action dialog showing the seed code with **Share Seed** and **Play Seed Again**.
  4. **Settings:** Grouped cards for **Board Highlights** (4 toggles), **Assist & Checking** (2 toggles, using `"candidates"` terminology), **Feedback & Appearance** (Sound on Completion, Haptic Feedback, Theme segmented pill: `System` / `Light` / `Dark`).
- **Voice & Terminology:** Calm, concise, sentence case for descriptions/prompts, Title Case for difficulty badges and short buttons. Always use **Normal**, **Candidate**, **Seed**, and **Given**.

---

## 6. Left to the Builder

The following implementation details are intentionally left to the builder:
- Exact Kotlin, Gradle, AGP, and Compose Multiplatform stable versions compatible with Java 21 and the installed Android SDK.
- Exact Android applicationId (e.g. `com.gridline.app`), minSdk (e.g. 24+), targetSdk/compileSdk matching installed SDK platforms, and versionName/versionCode.
- Exact bundled completion chime asset (short, calm, pleasant synthesized WAV/OGG < 50 KB) and simple vector/adaptive launcher icon matching the Gridline mark.
- Exact clue-removal / technique-grading tuning parameters to hit fast generation (< 250 ms) with reliably distinct Easy / Medium / Hard puzzles.
- Internal helper decomposition, Compose `@Preview` coverage, and unit test organization.
- Safe-area / edge-to-edge system bar inset handling (`WindowInsets.systemBars` / `statusBars` / `navigationBars`).

---

## 7. Verification Strategy

- **Engine unit tests (`commonTest`):**
  - Same seed always produces identical givens & solution across repeated runs and different call orders.
  - Golden-seed regression tests pinning the exact 81-character givens/solution strings for sample v1 seeds (e.g., `E-4M9K2P`, `M-8Q3X7T`, `H-7K2M9Q`) so future refactors cannot drift cross-device output.
  - Generated puzzles across Easy, Medium, and Hard all have **exactly 1 unique solution**.
  - Seed validation accepts valid codes (case-insensitive, trimmed) and rejects invalid formats.
  - Logical grader and Hint solver never return a cell when an incorrect Normal entry exists; return a valid next solvable empty cell when board state is consistent.
- **Domain unit tests (`commonTest`):**
  - Smart auto-remove rule behaves correctly both with Auto-check ON (removes only on correct entry) and OFF (removes on any Normal entry).
  - Undo/Redo accurately restores removed peer candidates and error flags.
  - Manual Check flags only wrong cells in the requested scope and reports clean scope accurately.
  - Completion stops timer, triggers personal best logic accurately, saves history, and clears active game.
- **Android build & device check:**
  - `./gradlew :composeApp:assembleDebug` and `:composeApp:testDebugUnitTest` pass cleanly.
  - Visually verify Light and AMOLED Dark screens on an Android emulator/device (including `360dp` narrow viewport, 9-candidate cell, overlapping highlight states, opaque Pause, Hint warning banner, and Completion modal).
