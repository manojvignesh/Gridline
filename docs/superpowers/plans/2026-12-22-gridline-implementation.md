# Gridline Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build the offline-first, Android-first **Gridline** Sudoku app using Compose Multiplatform (Kotlin Multiplatform) with deterministic cross-device seed generation, complete gameplay assists, local stats/history, Light & AMOLED Dark themes, and iOS-ready `commonMain` architecture.

**Architecture:** Single KMP Gradle module (`composeApp`) with `commonMain` holding 100% of the pure Kotlin deterministic Sudoku engine, immutable domain state/reducer, JSON-backed repositories, Material 3 theme, and Compose UI, while `androidMain` implements only 3 tiny `expect`/`actual` hooks (`PlatformStorage`, `PlatformSharer`, `PlatformSoundPlayer`). Future iOS enablement requires adding `iosMain` actuals and an Xcode host wrapper without touching engine, domain, or UI code.

**Tech Stack:** Kotlin Multiplatform, Compose Multiplatform (Material 3 + Compose Resources), `kotlinx-serialization-json`, `kotlinx-coroutines-core`, `kotlin-test`, Gradle Wrapper (Java 21, Android `compileSdk = 36`, `targetSdk = 36`, `minSdk = 24`).

**Spec:** [docs/superpowers/specs/2026-12-22-gridline-design.md](file:///Users/manojvignesh/Documents/code/Gridline/docs/superpowers/specs/2026-12-22-gridline-design.md)

## Global Constraints

- **Offline-first, zero backend:** No network permissions, no accounts, no ads, and no link sharing (`gridline.app` deep links are deferred out of v1).
- **Deterministic engine (`v1`):** Pure Kotlin `ULong`/`Int` arithmetic only—no `kotlin.random.Random`, no floating-point randomness, no clocks, no `HashMap` iteration order, and no platform APIs inside `engine/`.
- **Exact terminology:** Always use **Normal** (not "Pen"/"Answer"), **Candidate** (not "Pencil"/"Notes"), **Seed**, and **Given**. Never mention any external puzzle publication anywhere in code, docs, or assets.
- **Intentional seed placement:** Compact `#` Enter Seed button on Home; seed code hidden from Game Screen top bar (revealed in Share dialog); seed code inside Stats & History row action dialog.
- **Theme & typography:** Full Light (`#F7F9FC` / `#FFFFFF` / `#0037B0`) and AMOLED Dark (`#000000` / `#1D4ED8`) parity matching the approved **Gridline** Stitch design system; `Manrope`, `Commissioner`, and `Red Hat Mono` with `fontFeatureSettings = "tnum"` on all grid digits, timers, and stats metrics.
- **Mobile ergonomics:** Support `360dp–430dp` portrait widths without clipping; expose `48×48dp` minimum hit areas for compact visual controls (`36–40dp` icon buttons, Copy button, Theme tabs); opaque Pause overlay fully obscuring the board.
- **Local dev environment:** Java 21 at `/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home`, Android SDK platform `android-36`, build-tools `35.0.0` & `36.0.0`. No global `gradle` installed (bootstrap `./gradlew` in Task 1).
- **Deferred (do not build in v1):** Explain hint walkthrough, Reveal Cell/Row/Column/Box, link sharing, CSV/JSON export, `iosApp` Xcode target.

## Review Focus

1. **Malformed or pasted seeds with whitespace/lowercase** (e.g. `"  m-8q3x7t \n"`, `"E-123"`, `"X-ABCDEF"`, `"H-7K2M9Q!"`) — must trim/uppercase valid `[EMH]-[A-Z0-9]{6}` codes and cleanly reject invalid ones without throwing. *(Pinned in Task 2.)*
2. **Auto-check / Auto-remove interaction edge cases** — toggling Auto-check ON mid-game must immediately flag existing wrong Normal digits; toggling OFF keeps prior flags; with Auto-check OFF, placing a wrong Normal digit must still auto-remove peer candidates so correctness never leaks. *(Pinned in Task 6.)*
3. **Undo/Redo restoring peer candidates across row, column, and box overlap plus error flags** — undoing a Normal entry must restore every removed candidate bit exactly once and restore the previous cell/error state; Redo must re-apply them identically. *(Pinned in Task 6.)*
4. **Full 81-cell board with mistakes (Auto-check OFF) and repeated Manual Check taps** — must display *"Every cell is filled, but something isn't right. Use Check to find it."* without identifying which cell is wrong (clearing on edit), and Manual Check must not double-count already-flagged errors in `mistakesCount`. *(Pinned in Task 6.)*
5. **Corrupt/truncated persisted JSON & timers ≥ 1 hour** — repository reads must recover safely to defaults without crashing; `formatElapsed(3728)` must render `"1:02:08"` cleanly with `tabular-nums`. *(Pinned in Tasks 5 and 7.)*

---

## File Structure Overview

```text
Gridline/
  settings.gradle.kts
  build.gradle.kts
  gradle.properties
  gradle/libs.versions.toml
  gradle/wrapper/...
  composeApp/
    build.gradle.kts
    src/
      commonMain/
        composeResources/font/       # Manrope, Commissioner, Red Hat Mono TTFs
        kotlin/com/gridline/app/
          engine/
            SplitMix64.kt
            SeedCodec.kt
            BoardGeometry.kt
            SudokuSolver.kt
            LogicalSolver.kt
            PuzzleGenerator.kt
          domain/
            Models.kt
            StatsCalculator.kt
            GameState.kt
            GameReducer.kt
          data/
            GridlineRepository.kt
          platform/
            PlatformContracts.kt
          theme/
            GridlineColors.kt
            GridlineTypography.kt
            GridlineShapes.kt
            GridlineTheme.kt
          ui/
            components/GridlineComponents.kt
            game/TimeFormatter.kt
            game/SudokuBoard.kt
            game/GameControls.kt
            game/GameScreen.kt
            home/HomeScreen.kt
            stats/StatsScreen.kt
            settings/SettingsScreen.kt
          App.kt
      commonTest/kotlin/com/gridline/app/
        engine/
          SeedCodecTest.kt
          SudokuSolverTest.kt
          LogicalSolverTest.kt
          PuzzleGeneratorTest.kt
        domain/
          StatsCalculatorTest.kt
          GameReducerTest.kt
        data/
          GridlineRepositoryTest.kt
        ui/
          TimeFormatterTest.kt
      androidMain/
        AndroidManifest.xml
        res/raw/completion_chime.wav
        res/drawable/...
        res/values/themes.xml
        kotlin/com/gridline/app/
          MainActivity.kt
          platform/PlatformContracts.android.kt
```

---

### Task 1: Project Scaffold, Theme Tokens & Resources

**Files:**
- Create: `.gitignore`, `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties`, `gradle/libs.versions.toml`, `gradle/wrapper/*`, `gradlew`, `composeApp/build.gradle.kts`
- Create: `composeApp/src/androidMain/AndroidManifest.xml`, `composeApp/src/androidMain/res/values/themes.xml`, `composeApp/src/androidMain/res/raw/completion_chime.wav`
- Create: `composeApp/src/commonMain/composeResources/font/*.ttf` (Manrope 500/600/700, Commissioner 400/500/600, Red Hat Mono 500/600)
- Create: `composeApp/src/commonMain/kotlin/com/gridline/app/theme/GridlineColors.kt`
- Create: `composeApp/src/commonMain/kotlin/com/gridline/app/theme/GridlineTypography.kt`
- Create: `composeApp/src/commonMain/kotlin/com/gridline/app/theme/GridlineShapes.kt`
- Create: `composeApp/src/commonMain/kotlin/com/gridline/app/theme/GridlineTheme.kt`
- Create: `composeApp/src/androidMain/kotlin/com/gridline/app/MainActivity.kt`

**Interfaces:**
- Produces:
  - `GridlineExtendedColors` (`success`, `onSuccess`, `successContainer`, `onSuccessContainer`, `surfaceContainerLowest`, `surfaceContainerLow`, `surfaceContainer`, `surfaceContainerHigh`, `surfaceContainerHighest`)
  - `LocalGridlineColors: ProvidableCompositionLocal<GridlineExtendedColors>`
  - `GridlineTypographyTokens` (`displayLgMobile`, `headlineLgMobile`, `headlineMd`, `titleLg`, `titleMd`, `bodyLg`, `bodyMd`, `labelLg`, `labelMd`, `labelSm`, `monoMd`, `monoSm`, `gridDigit`, `gridNormalDigit`, `gridCandidate`)
  - `GridlineSpacing` (`gutterXs = 4.dp`, `gutterSm = 8.dp`, `gutterMd = 12.dp`, `gutterLg = 16.dp`, `gutterXl = 24.dp`, `section = 32.dp`, `pageMargin = 16.dp`)
  - `GridlineMotion` (`StateChangeMs = 100`, `SurfaceEnterMs = 240`, `SurfaceExitMs = 150`)
  - `@Composable fun GridlineTheme(darkTheme: Boolean, content: @Composable () -> Unit)`

- [ ] **Step 1: Initialize git repository and `.gitignore`**

Run `git init` and write `.gitignore` ignoring `.gradle/`, `build/`, `local.properties`, `.idea/`, `*.iml`, `*.apk`, `*.aab`, `.DS_Store`.

- [ ] **Step 2: Configure Gradle Wrapper & KMP/Compose Multiplatform build files**

Download/bootstrap the official Gradle wrapper (`8.10`+ or compatible with AGP + KMP + Compose Multiplatform stable), configure `gradle/libs.versions.toml` with compatible stable versions of Kotlin, Compose Multiplatform, AGP, `kotlinx-serialization-json`, `kotlinx-coroutines-core`, `androidx-activity-compose`, and `kotlin-test`. Set Android `namespace = "com.gridline.app"`, `applicationId = "com.gridline.app"`, `compileSdk = 36`, `targetSdk = 36`, `minSdk = 24`, Java 21 toolchain. Configure `local.properties` pointing to `~/Library/Android/sdk` (gitignored).

- [ ] **Step 3: Bundle fonts and synthesized completion chime**

Download the static/variable TTF files for **Manrope**, **Commissioner**, and **Red Hat Mono** (Apache/OFL Google Fonts) into `composeApp/src/commonMain/composeResources/font/` and generate a clean, calm ~0.45 s soft major-third harmonic chime WAV (< 45 KB) into `composeApp/src/androidMain/res/raw/completion_chime.wav` via a short Python script using `wave` + `math`.

- [ ] **Step 4: Implement theme tokens matching spec §5.6 verbatim**

Implement `GridlineColors.kt`, `GridlineTypography.kt` (loading `Res.font.*` with `fontFeatureSettings = "tnum"` on numeric styles; `gridDigit = 22.sp / Bold`, `gridNormalDigit = 20.sp / Medium`, `gridCandidate = 9.sp / SemiBold / lineHeight 9.sp`), `GridlineShapes.kt` (`sm = 6.dp`, `default = 10.dp`, `md = 12.dp`, `lg = 14.dp`, `xl = 20.dp`, `full = 9999.dp`), and `GridlineTheme.kt` wiring Light (`#F7F9FC`/`#FFFFFF`/`#0037B0`) and AMOLED Dark (`#000000`/`#1D4ED8`/`#EFEFFF`) color schemes plus `SystemBars` appearance.

- [ ] **Step 5: Add minimal `MainActivity.kt`, `AndroidManifest.xml`, and `themes.xml`**

Edge-to-edge enabled, no network permissions, rendering a placeholder `GridlineTheme` surface displaying `"Gridline"`.

- [ ] **Step 6: Verify build**

Run: `./gradlew :composeApp:assembleDebug :composeApp:testDebugUnitTest`
Expected: `BUILD SUCCESSFUL`

- [ ] **Step 7: Commit**

```bash
git add -A
git commit -m "scaffold compose multiplatform app and gridline theme"
```

---

### Task 2: Deterministic Seed Codec, SplitMix64 PRNG & Board Geometry

**Files:**
- Create: `composeApp/src/commonMain/kotlin/com/gridline/app/engine/SplitMix64.kt`
- Create: `composeApp/src/commonMain/kotlin/com/gridline/app/engine/SeedCodec.kt`
- Create: `composeApp/src/commonMain/kotlin/com/gridline/app/engine/BoardGeometry.kt`
- Test: `composeApp/src/commonTest/kotlin/com/gridline/app/engine/SeedCodecTest.kt`

**Interfaces:**
- Produces:
  - `enum class Difficulty(val prefix: Char, val label: String)` (`EASY('E', "Easy")`, `MEDIUM('M', "Medium")`, `HARD('H', "Hard")`)
  - `data class ParsedSeed(val canonical: String, val difficulty: Difficulty, val payload: String)`
  - `class SplitMix64(seed: ULong)` with `fun nextULong(): ULong`, `fun nextInt(bound: Int): Int`, `fun shuffle(values: IntArray)`
  - `object SeedCodec` with:
    - `const val VERSION = "v1"`
    - `const val ALPHABET = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ"`
    - `fun parseSeed(raw: String): ParsedSeed?`
    - `fun hashToSeed(canonicalSeed: String): ULong` (FNV-1a 64-bit over `"v1:$canonicalSeed"` ASCII bytes)
    - `fun generateCandidateSeed(difficulty: Difficulty, prng: SplitMix64): String`
  - `object BoardGeometry` with:
    - `val PEERS: Array<IntArray>` (20 distinct peer indices per cell `0..80`)
    - `val ROWS: Array<IntArray>`, `val COLS: Array<IntArray>`, `val BOXES: Array<IntArray>`, `val UNITS: Array<IntArray>` (all 27 units)
    - `fun rowOf(index: Int): Int`, `fun colOf(index: Int): Int`, `fun boxOf(index: Int): Int`, `fun indexOf(row: Int, col: Int): Int`
    - `fun digitBit(digit: Int): Int` (`1 shl digit`) and `const val ALL_DIGITS_MASK: Int` (bits `1..9`)

- [ ] **Step 1: Write failing tests in `SeedCodecTest.kt`**

```kotlin
class SeedCodecTest {
    @Test fun parseSeed_normalizesWhitespaceAndCase() {
        val parsed = SeedCodec.parseSeed("  m-8q3x7t \n")
        assertEquals(ParsedSeed("M-8Q3X7T", Difficulty.MEDIUM, "8Q3X7T"), parsed)
    }

    @Test fun parseSeed_acceptsDigitsZeroAndOneForCompatibility() {
        assertNotNull(SeedCodec.parseSeed("E-01ABCD"))
    }

    @Test fun parseSeed_rejectsMalformedSeeds() {
        listOf("", "E-123", "X-ABCDEF", "H-7K2M9Q!", "H7K2M9Q", "E-1234567").forEach { raw ->
            assertNull(SeedCodec.parseSeed(raw), "Expected null for '$raw'")
        }
    }

    @Test fun hashToSeed_isDeterministicAndVersioned() {
        val a = SeedCodec.hashToSeed("H-7K2M9Q")
        val b = SeedCodec.hashToSeed("H-7K2M9Q")
        assertEquals(a, b)
        assertNotEquals(a, SeedCodec.hashToSeed("M-7K2M9Q"))
    }

    @Test fun generateCandidateSeed_usesUnambiguousAlphabet() {
        val prng = SplitMix64(42UL)
        repeat(50) {
            val seed = SeedCodec.generateCandidateSeed(Difficulty.HARD, prng)
            assertTrue(seed.startsWith("H-"))
            assertEquals(8, seed.length)
            assertTrue(seed.drop(2).all { it in SeedCodec.ALPHABET })
        }
    }

    @Test fun splitMix64_sameSeedProducesSameSequenceAndValidPermutation() {
        val p1 = SplitMix64(123456UL)
        val p2 = SplitMix64(123456UL)
        repeat(20) { assertEquals(p1.nextULong(), p2.nextULong()) }

        val arr = IntArray(81) { it }
        p1.shuffle(arr)
        assertEquals((0..80).toList(), arr.sorted())
    }

    @Test fun boardGeometry_hasExactPeerAndUnitCounts() {
        assertEquals(81, BoardGeometry.PEERS.size)
        BoardGeometry.PEERS.forEachIndexed { idx, peers ->
            assertEquals(20, peers.size)
            assertFalse(idx in peers)
        }
        assertEquals(27, BoardGeometry.UNITS.size)
    }
}
```

- [ ] **Step 2: Run test to verify failure**

Run: `./gradlew :composeApp:testDebugUnitTest --tests "com.gridline.app.engine.SeedCodecTest"`
Expected: FAIL (unresolved symbols)

- [ ] **Step 3: Implement `SplitMix64.kt`, `SeedCodec.kt`, and `BoardGeometry.kt`**

Use exact wrapping `ULong` constants for SplitMix64 (`0x9E3779B97F4A7C15UL`, `0xBF58476D1CE4E5B9UL`, `0x94D049BB133111EBUL`) and FNV-1a 64-bit (`0xCBF29CE484222325UL`, `0x100000001B3UL`). `nextInt(bound)` uses rejection sampling (`ULong.MAX_VALUE` modulo bias-free) with `require(bound > 0)`. `parseSeed` trims, uppercases, and matches `^[EMH]-[A-Z0-9]{6}$`.

- [ ] **Step 4: Run test to verify pass**

Run: `./gradlew :composeApp:testDebugUnitTest --tests "com.gridline.app.engine.SeedCodecTest"`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add composeApp/src/commonMain/kotlin/com/gridline/app/engine composeApp/src/commonTest/kotlin/com/gridline/app/engine/SeedCodecTest.kt
git commit -m "add deterministic seed codec, splitmix64 prng, and board geometry"
```

---

### Task 3: Backtracking Solver, Logical Grader & Hint Finder

**Files:**
- Create: `composeApp/src/commonMain/kotlin/com/gridline/app/engine/SudokuSolver.kt`
- Create: `composeApp/src/commonMain/kotlin/com/gridline/app/engine/LogicalSolver.kt`
- Test: `composeApp/src/commonTest/kotlin/com/gridline/app/engine/SudokuSolverTest.kt`
- Test: `composeApp/src/commonTest/kotlin/com/gridline/app/engine/LogicalSolverTest.kt`

**Interfaces:**
- Consumes: `SplitMix64`, `BoardGeometry`, `Difficulty`
- Produces:
  - `object SudokuSolver` with:
    - `fun isValidBoard(board: IntArray): Boolean`
    - `fun solveFirst(board: IntArray, prng: SplitMix64? = null): IntArray?` (returns new solved `IntArray(81)` or `null`)
    - `fun countSolutions(board: IntArray, limit: Int = 2): Int` (stops early once `count >= limit`; uses MRV bitmask cell picking for microsecond speed)
  - `enum class Technique` (`NAKED_SINGLE`, `HIDDEN_SINGLE`, `LOCKED_CANDIDATES`, `NAKED_PAIR`, `HIDDEN_PAIR`, `NAKED_TRIPLE`, `HIDDEN_TRIPLE`, `X_WING`)
  - `data class GradeResult(val solved: Boolean, val maxTechnique: Technique?, val difficulty: Difficulty?)`
  - `sealed interface HintResult { data object BoardHasErrors : HintResult; data class HighlightCell(val index: Int) : HintResult }`
  - `object LogicalSolver` with:
    - `fun computeLegalCandidates(board: IntArray): IntArray` (81 bitmasks using bits `1..9`)
    - `fun grade(givens: IntArray): GradeResult`
    - `fun findHint(currentBoard: IntArray, solution: IntArray): HintResult`

- [ ] **Step 1: Write failing tests in `SudokuSolverTest.kt` and `LogicalSolverTest.kt`**

Cover:
- `solveFirst` solves a known puzzle accurately and generates a valid complete board from an empty array given a `SplitMix64` (identical for same seed, different for different seed).
- `countSolutions` returns `1` for a unique puzzle, `2` (capped) for an empty board or a puzzle missing key uniqueness clues, and `0` for a contradictory board.
- `LogicalSolver.grade` classifies a singles-only puzzle as `Difficulty.EASY` and returns `solved = true`.
- `LogicalSolver.findHint` returns `HintResult.BoardHasErrors` when any filled cell disagrees with `solution` (even when empty cells remain).
- `LogicalSolver.findHint` returns `HintResult.HighlightCell(idx)` where `currentBoard[idx] == 0` for a valid partial board.
- `LogicalSolver.findHint` applies eliminations internally to reach a single—and falls back cleanly to the empty cell with fewest remaining legal candidates (tie-broken by lowest index) if a valid non-error board requires techniques beyond `X_WING`.
- Note: `LogicalSolver.grade` maps `maxTechnique` cleanly: `NAKED_SINGLE`/`HIDDEN_SINGLE` → `EASY`; `LOCKED_CANDIDATES`/`NAKED_PAIR`/`HIDDEN_PAIR` → `MEDIUM`; `NAKED_TRIPLE`/`HIDDEN_TRIPLE`/`X_WING` (or harder unique boards if caller chooses) → `HARD`.

- [ ] **Step 2: Run tests to verify failure**

Run: `./gradlew :composeApp:testDebugUnitTest --tests "com.gridline.app.engine.SudokuSolverTest" --tests "com.gridline.app.engine.LogicalSolverTest"`
Expected: FAIL

- [ ] **Step 3: Implement `SudokuSolver.kt` and `LogicalSolver.kt`**

Keep zero `HashMap`/`HashSet` iteration—use fixed `IntArray` loops `0..80`, `0..26`, `1..9` so execution order is 100% deterministic across JVM and Kotlin/Native.

- [ ] **Step 4: Run tests to verify pass**

Run: `./gradlew :composeApp:testDebugUnitTest --tests "com.gridline.app.engine.SudokuSolverTest" --tests "com.gridline.app.engine.LogicalSolverTest"`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add composeApp/src/commonMain/kotlin/com/gridline/app/engine/SudokuSolver.kt composeApp/src/commonMain/kotlin/com/gridline/app/engine/LogicalSolver.kt composeApp/src/commonTest/kotlin/com/gridline/app/engine/SudokuSolverTest.kt composeApp/src/commonTest/kotlin/com/gridline/app/engine/LogicalSolverTest.kt
git commit -m "add backtracking solver, logical grader, and hint finder"
```

---

### Task 4: Deterministic Puzzle Generator & Golden-Seed Regression Tests

**Files:**
- Create: `composeApp/src/commonMain/kotlin/com/gridline/app/engine/PuzzleGenerator.kt`
- Test: `composeApp/src/commonTest/kotlin/com/gridline/app/engine/PuzzleGeneratorTest.kt`

**Interfaces:**
- Consumes: `SplitMix64`, `SeedCodec`, `Difficulty`, `SudokuSolver`, `LogicalSolver`, `GradeResult`
- Produces:
  - `data class GeneratedPuzzle(val seed: String, val difficulty: Difficulty, val givens: IntArray, val solution: IntArray)`
  - `object PuzzleGenerator` with:
    - `fun generatePuzzle(rawSeed: String): GeneratedPuzzle` (parses canonical seed, uses `SplitMix64(SeedCodec.hashToSeed(parsed.canonical))`, throws `IllegalArgumentException` if malformed)
    - `fun generateNewPuzzle(difficulty: Difficulty, seenSeeds: Set<String>, entropy: ULong): GeneratedPuzzle` (draws candidate seeds deterministically from `SplitMix64(entropy)` skipping any in `seenSeeds`)

- [ ] **Step 1: Write failing tests in `PuzzleGeneratorTest.kt`**

Cover:
- `generatePuzzle` called repeatedly for `E-4M9K2P`, `M-8Q3X7T`, `H-7K2M9Q` produces bit-identical `givens` and `solution` every time.
- Every generated puzzle across 10 seeds per difficulty (`EASY`, `MEDIUM`, `HARD`) has `SudokuSolver.countSolutions(p.givens, 2) == 1` and `p.solution` satisfies `SudokuSolver.isValidBoard`.
- `generatePuzzle` accepts lowercase/padded input (`" h-7k2m9q "`) and stores canonical `"H-7K2M9Q"`.
- `generateNewPuzzle` skips every seed present in `seenSeeds`.
- Golden-seed regression test asserting the exact 81-char `givens` and `solution` strings for `E-4M9K2P`, `M-8Q3X7T`, and `H-7K2M9Q` (captured on the first verified green run of the frozen `v1` generator, then locked).
- Log average/max generation time (ms) per difficulty for 10 seeds to confirm fast mobile responsiveness.

- [ ] **Step 2: Run test to verify failure**

Run: `./gradlew :composeApp:testDebugUnitTest --tests "com.gridline.app.engine.PuzzleGeneratorTest"`
Expected: FAIL

- [ ] **Step 3: Implement `PuzzleGenerator.kt`**

Algorithm (frozen as `v1`):
1. Derive `prng = SplitMix64(SeedCodec.hashToSeed(parsed.canonical))`.
2. In a deterministic loop up to a fixed retry cap (e.g. `24` attempts for `EASY`/`MEDIUM`, `40` for `HARD`—tuned during Step 4 so each tier generates reliably fast and feels distinct):
   - Generate a complete solution via `SudokuSolver.solveFirst(IntArray(81), prng)`.
   - Shuffle indices `0..80` using `prng.shuffle(...)` (symmetric pair carving optional, or single-cell carving preserving rotational symmetry first).
   - Remove clues one by one only while `SudokuSolver.countSolutions(candidate, 2) == 1`, stopping at the target clue band (`EASY`: 36–45 givens, `MEDIUM`: 30–36 givens, `HARD`: 24–31 givens).
   - Grade with `LogicalSolver.grade(candidate)`; return immediately when `grade.solved && grade.difficulty == parsed.difficulty`.
3. If the bounded retry cap finishes without an exact tier match, return the closest valid unique-solution candidate seen during the deterministic loop (still 100% deterministic and unique).

- [ ] **Step 4: Run test, tune clue/retry thresholds if needed, and pin golden-seed strings**

Run: `./gradlew :composeApp:testDebugUnitTest --tests "com.gridline.app.engine.PuzzleGeneratorTest"`
Verify generation times (< 250 ms median across tiers) and replace placeholder golden strings with the exact verified `v1` outputs, then re-run to confirm PASS.

- [ ] **Step 5: Commit**

```bash
git add composeApp/src/commonMain/kotlin/com/gridline/app/engine/PuzzleGenerator.kt composeApp/src/commonTest/kotlin/com/gridline/app/engine/PuzzleGeneratorTest.kt
git commit -m "add deterministic puzzle generator and golden seed tests"
```

---

### Task 5: Domain Models, Stats Calculator, Repository & Platform Hooks

**Files:**
- Create: `composeApp/src/commonMain/kotlin/com/gridline/app/domain/Models.kt`
- Create: `composeApp/src/commonMain/kotlin/com/gridline/app/domain/StatsCalculator.kt`
- Create: `composeApp/src/commonMain/kotlin/com/gridline/app/platform/PlatformContracts.kt`
- Create: `composeApp/src/commonMain/kotlin/com/gridline/app/data/GridlineRepository.kt`
- Create: `composeApp/src/androidMain/kotlin/com/gridline/app/platform/PlatformContracts.android.kt`
- Test: `composeApp/src/commonTest/kotlin/com/gridline/app/domain/StatsCalculatorTest.kt`
- Test: `composeApp/src/commonTest/kotlin/com/gridline/app/data/GridlineRepositoryTest.kt`

**Interfaces:**
- Produces:
  - `@Serializable` data classes:
    - `enum class ThemeMode { SYSTEM, LIGHT, DARK }`
    - `enum class InputMode { NORMAL, CANDIDATE }`
    - `enum class CheckScope { CELL, ROW, COLUMN, BOX }`
    - `enum class AppRoute { HOME, GAME, STATS, SETTINGS }`
    - `data class Settings(val highlightRow: Boolean = true, val highlightColumn: Boolean = true, val highlightBox: Boolean = true, val highlightIdentical: Boolean = true, val autoCheck: Boolean = false, val autoRemoveCandidates: Boolean = true, val soundOnCompletion: Boolean = true, val hapticFeedback: Boolean = true, val themeMode: ThemeMode = ThemeMode.SYSTEM)`
    - `data class ActiveGame(val seed: String, val difficulty: Difficulty, val userEntries: List<Int>, val candidates: List<Int>, val errorFlags: List<Boolean>, val elapsedSeconds: Int, val hintsUsed: Int, val mistakesCount: Int, val selectedIndex: Int?, val inputMode: InputMode, val hintCellIndex: Int?, val updatedAtEpochMs: Long)`
    - `data class CompletedPuzzle(val id: String, val seed: String, val difficulty: Difficulty, val elapsedSeconds: Int, val completedAtEpochMs: Long, val hintsUsed: Int, val mistakesCount: Int, val isReplay: Boolean)`
    - `data class DifficultyStats(val completedCount: Int, val bestSeconds: Int?, val averageSeconds: Int?)`
  - `object StatsCalculator` with:
    - `fun compute(history: List<CompletedPuzzle>, filter: Difficulty?): DifficultyStats` (excludes `isReplay == true`)
    - `fun isPersonalBest(history: List<CompletedPuzzle>, difficulty: Difficulty, elapsedSeconds: Int, isReplay: Boolean): Boolean`
    - `fun originalCompletionSeconds(history: List<CompletedPuzzle>, canonicalSeed: String): Int?`
    - `fun hasNonReplayCompletion(history: List<CompletedPuzzle>, canonicalSeed: String): Boolean`
  - `interface KeyValueStorage { fun read(key: String): String?; fun write(key: String, value: String); fun delete(key: String) }`
  - `expect class PlatformStorage : KeyValueStorage`
  - `expect class PlatformSharer { fun shareText(text: String, title: String) }`
  - `expect class PlatformSoundPlayer { fun playCompletionChime(); fun release() }`
  - `class GridlineRepository(storage: KeyValueStorage)` with `loadSettings()`, `saveSettings()`, `loadActiveGame()`, `saveActiveGame()`, `clearActiveGame()`, `loadHistory()`, `saveHistory()`, `loadSeenSeeds()`, `saveSeenSeeds()`.

- [ ] **Step 1: Write failing tests in `StatsCalculatorTest.kt` and `GridlineRepositoryTest.kt`**

Pin:
- `StatsCalculator.compute` excludes `isReplay = true` from `completedCount`, `bestSeconds`, and `averageSeconds` (returns `completedCount = 0, bestSeconds = null, averageSeconds = null` when only replays or empty).
- `isPersonalBest` returns `true` for the first non-replay completion in a difficulty, `true` when strictly faster than prior best, `false` when equal or slower, and always `false` when `isReplay = true`.
- `originalCompletionSeconds` returns the non-replay time even if faster replays exist later.
- `GridlineRepository` round-trips all 4 JSON keys (`settings.json`, `active_game.json`, `history.json`, `seen_seeds.json`) through an in-memory `FakeStorage`.
- Corrupt/truncated JSON in any key returns safe defaults (`Settings()`, `null`, `emptyList()`, `emptySet()`) without throwing.

- [ ] **Step 2: Run tests to verify failure**

Run: `./gradlew :composeApp:testDebugUnitTest --tests "com.gridline.app.domain.StatsCalculatorTest" --tests "com.gridline.app.data.GridlineRepositoryTest"`
Expected: FAIL

- [ ] **Step 3: Implement models, `StatsCalculator`, `PlatformContracts`, `GridlineRepository`, and Android actuals**

Android `PlatformStorage` writes atomically to `context.filesDir` (write `.tmp`, then rename). `PlatformSharer` launches `Intent.createChooser(Intent(ACTION_SEND).setType("text/plain")...)` with `FLAG_ACTIVITY_NEW_TASK` if needed. `PlatformSoundPlayer` loads `R.raw.completion_chime` via `SoundPool` with `USAGE_GAME` / `CONTENT_TYPE_SONIFICATION`.

- [ ] **Step 4: Run tests to verify pass**

Run: `./gradlew :composeApp:testDebugUnitTest --tests "com.gridline.app.domain.StatsCalculatorTest" --tests "com.gridline.app.data.GridlineRepositoryTest"`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add composeApp/src/commonMain/kotlin/com/gridline/app/domain composeApp/src/commonMain/kotlin/com/gridline/app/data composeApp/src/commonMain/kotlin/com/gridline/app/platform composeApp/src/androidMain/kotlin/com/gridline/app/platform composeApp/src/commonTest/kotlin/com/gridline/app/domain/StatsCalculatorTest.kt composeApp/src/commonTest/kotlin/com/gridline/app/data/GridlineRepositoryTest.kt
git commit -m "add domain models, stats calculator, json repository, and android platform hooks"
```

---

### Task 6: Game Session State Machine & Reducer

**Files:**
- Create: `composeApp/src/commonMain/kotlin/com/gridline/app/domain/GameState.kt`
- Create: `composeApp/src/commonMain/kotlin/com/gridline/app/domain/GameReducer.kt`
- Test: `composeApp/src/commonTest/kotlin/com/gridline/app/domain/GameReducerTest.kt`

**Interfaces:**
- Consumes: `GeneratedPuzzle`, `Settings`, `InputMode`, `CheckScope`, `ActiveGame`, `CompletedPuzzle`, `BoardGeometry`, `LogicalSolver`, `HintResult`, `StatsCalculator`
- Produces:
  - `sealed interface GameBanner { data object HintBoardHasErrors : GameBanner; data object FullBoardWithErrors : GameBanner }`
  - `data class UndoDelta(val cellIndex: Int, val prevValue: Int, val nextValue: Int, val prevCandidates: Int, val nextCandidates: Int, val prevError: Boolean, val nextError: Boolean, val removedPeerCandidates: List<Pair<Int, Int>>)`
  - `data class CompletionSummary(val record: CompletedPuzzle, val isPersonalBest: Boolean)`
  - `data class GameUiState(...)` holding `seed`, `difficulty`, `givens: List<Int>`, `solution: List<Int>`, `userEntries: List<Int>`, `candidates: List<Int>`, `errorFlags: List<Boolean>`, `selectedIndex: Int?`, `hintCellIndex: Int?`, `inputMode: InputMode`, `elapsedSeconds: Int`, `hintsUsed: Int`, `mistakesCount: Int`, `manualPaused: Boolean`, `modalPaused: Boolean`, `settingsPaused: Boolean`, `backgroundPaused: Boolean`, `banner: GameBanner?`, `toastMessage: String?`, `undoStack: List<UndoDelta>`, `redoStack: List<UndoDelta>`, `completion: CompletionSummary?`, plus computed properties `isTimerRunning`, `showOpaquePauseOverlay`, `filledCellsCount`, `completedDigits: Set<Int>`, `canCheckSelectedCell: Boolean`, `toActiveGame(nowMs: Long): ActiveGame`.
  - `object GameReducer` with pure functions:
    - `fun startNew(puzzle: GeneratedPuzzle): GameUiState`
    - `fun restore(puzzle: GeneratedPuzzle, active: ActiveGame, startBackgroundPaused: Boolean = false): GameUiState`
    - `fun selectCell(state: GameUiState, index: Int): GameUiState`
    - `fun setInputMode(state: GameUiState, mode: InputMode): GameUiState`
    - `fun enterDigit(state: GameUiState, digit: Int, settings: Settings, history: List<CompletedPuzzle>, nowMs: Long, nextId: () -> String): GameUiState`
    - `fun erase(state: GameUiState): GameUiState`
    - `fun undo(state: GameUiState): GameUiState`
    - `fun redo(state: GameUiState): GameUiState`
    - `fun requestHint(state: GameUiState): GameUiState`
    - `fun manualCheck(state: GameUiState, scope: CheckScope): GameUiState`
    - `fun applySettingsChange(state: GameUiState, old: Settings, new: Settings): GameUiState`
    - `fun tickSecond(state: GameUiState): GameUiState`
    - `fun setManualPaused(state: GameUiState, paused: Boolean): GameUiState`
    - `fun setModalPaused(state: GameUiState, paused: Boolean): GameUiState`
    - `fun setSettingsPaused(state: GameUiState, paused: Boolean): GameUiState`
    - `fun onBackground(state: GameUiState): GameUiState`
    - `fun dismissBanner(state: GameUiState): GameUiState`
    - `fun dismissToast(state: GameUiState): GameUiState`

- [ ] **Step 1: Write failing tests in `GameReducerTest.kt`**

Cover every core rule + all Review Focus edge cases:
- Normal mode entry toggles same digit off, replaces different digit, ignores Given cells, clears candidate mask on that cell.
- Candidate mode toggles bit `1..9` on empty editable cells, ignores Given and filled Normal cells.
- Smart auto-remove candidates:
  - Auto-check ON + correct entry → removes peer candidates in row/col/box.
  - Auto-check ON + wrong entry → marks `errorFlags[idx] = true`, increments `mistakesCount`, does NOT remove peer candidates.
  - Auto-check OFF + wrong entry → does NOT mark error, STILL removes peer candidates (never leaks correctness).
- Undo/Redo: after placing a digit that removed peer candidates in row, col, and shared 3×3 box (and replaced a previous error), `undo` restores every single peer candidate bit, previous value, and error flag; `redo` re-applies them cleanly. New mutation clears `redoStack`.
- Toggling Auto-check ON mid-game immediately flags all existing wrong Normal digits and increments `mistakesCount` only for newly flagged ones; toggling OFF keeps existing error flags.
- Manual Check (`CELL`, `ROW`, `COLUMN`, `BOX`): flags wrong digits in scope only, does not double-count already-flagged errors, emits `"No mistakes in this cell."` / `"row."` / `"column."` / `"box."` toast when clean.
- Hint: returns `HintBoardHasErrors` banner without incrementing `hintsUsed` when errors exist; otherwise sets `hintCellIndex`, clears `selectedIndex` if it pointed at the hinted cell, increments `hintsUsed`; keeps hint on tapping other cells or toggling candidates; clears hint on entering a Normal digit in the hinted cell or on Undo/Redo/Erase.
- Full 81-cell board with wrong digit (Auto-check OFF) sets `GameBanner.FullBoardWithErrors` and clears it when any cell is edited/erased.
- Solving the 81st cell correctly stops timer, sets `completion` with accurate `isReplay`/`isPersonalBest`.
- Pause flags: `showOpaquePauseOverlay` is true only on `manualPaused || backgroundPaused`; `isTimerRunning` is false whenever *any* of the 4 pause flags is true or `completion != null`. Opening Settings while manually paused keeps manual pause active on return.

- [ ] **Step 2: Run test to verify failure**

Run: `./gradlew :composeApp:testDebugUnitTest --tests "com.gridline.app.domain.GameReducerTest"`
Expected: FAIL

- [ ] **Step 3: Implement `GameState.kt` and `GameReducer.kt`**

Exact copy strings from spec:
- Hint warning banner: `"Fix an incorrect entry first, or use Check to find it."`
- Full-board error banner: `"Every cell is filled, but something isn't right. Use Check to find it."`
- Clean check toasts: `"No mistakes in this cell."`, `"No mistakes in this row."`, `"No mistakes in this column."`, `"No mistakes in this box."`

- [ ] **Step 4: Run test to verify pass**

Run: `./gradlew :composeApp:testDebugUnitTest --tests "com.gridline.app.domain.GameReducerTest"`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add composeApp/src/commonMain/kotlin/com/gridline/app/domain/GameState.kt composeApp/src/commonMain/kotlin/com/gridline/app/domain/GameReducer.kt composeApp/src/commonTest/kotlin/com/gridline/app/domain/GameReducerTest.kt
git commit -m "implement game state machine and reducer rules"
```

---

### Task 7: Reusable UI Components, Time Formatter, Board & Keypad

**Files:**
- Create: `composeApp/src/commonMain/kotlin/com/gridline/app/ui/game/TimeFormatter.kt`
- Create: `composeApp/src/commonMain/kotlin/com/gridline/app/ui/components/GridlineComponents.kt`
- Create: `composeApp/src/commonMain/kotlin/com/gridline/app/ui/game/SudokuBoard.kt`
- Create: `composeApp/src/commonMain/kotlin/com/gridline/app/ui/game/GameControls.kt`
- Test: `composeApp/src/commonTest/kotlin/com/gridline/app/ui/TimeFormatterTest.kt`

**Interfaces:**
- Consumes: `GridlineTheme`, `LocalGridlineColors`, `GridlineTypographyTokens`, `GridlineSpacing`, `GameUiState`, `Settings`, `InputMode`, `BoardGeometry`
- Produces:
  - `fun formatElapsed(totalSeconds: Int): String` (`MM:SS` under 1 hour, `H:MM:SS` at/above 1 hour)
  - `TactilePrimaryButton`, `TactileSecondaryButton`, `TouchIconButton` (visible 36–40dp chrome inside `48.dp` min hit target), `PillSegmentedTabs`, `GridlineSwitchRow`, `DifficultyBadge`, `GridlineLogoMark` (drawn crisp geometric 3×3 Cobalt mark in Compose Canvas)
  - `@Composable fun SudokuBoard(state: GameUiState, settings: Settings, onCellClick: (Int) -> Unit, modifier: Modifier = Modifier)`
  - `@Composable fun UtilityActionRow(canUndo: Boolean, canRedo: Boolean, onUndo: () -> Unit, onRedo: () -> Unit, onErase: () -> Unit, onHint: () -> Unit, onCheck: () -> Unit)`
  - `@Composable fun InputModeToggle(mode: InputMode, onModeChange: (InputMode) -> Unit)`
  - `@Composable fun SudokuKeypad(mode: InputMode, completedDigits: Set<Int>, onDigitClick: (Int) -> Unit)`

- [ ] **Step 1: Write failing test in `TimeFormatterTest.kt`**

```kotlin
class TimeFormatterTest {
    @Test fun formatElapsed_handlesMinutesAndHours() {
        assertEquals("00:00", formatElapsed(0))
        assertEquals("06:34", formatElapsed(394))
        assertEquals("59:59", formatElapsed(3599))
        assertEquals("1:00:00", formatElapsed(3600))
        assertEquals("1:02:08", formatElapsed(3728))
    }
}
```

- [ ] **Step 2: Run test to verify failure**

Run: `./gradlew :composeApp:testDebugUnitTest --tests "com.gridline.app.ui.TimeFormatterTest"`
Expected: FAIL

- [ ] **Step 3: Implement `TimeFormatter.kt`, `GridlineComponents.kt`, `SudokuBoard.kt`, and `GameControls.kt`**

Pin key visual details from spec §5.3 & §5.6:
- `SudokuBoard`: outer `6.dp` corner radius; `2.dp` outer & 3×3 box gaps (`onSurface` in Light, `outline` in Dark); `1.dp` cell hairlines (`outlineVariant`).
- Highlight precedence: `Error` > `Hint` > `Selected` > `Identical` > `Peer` > `Default`.
- `Error`: `errorContainer` + `7.dp` circular dot top-right (`3.dp` inset); if also selected, floating `2.dp` `primary` inset border (`3.dp` inset, `4.dp` radius).
- `Hint`: `tertiaryContainer` fill with **no corner icon**; if also selected, floating `2.dp` `primary` inset border.
- `Selected`: `primary` (`#0037B0`) in Light / `primaryContainer` (`#1D4ED8`) in Dark, foreground `onPrimary` / `onPrimaryContainer`.
- `Identical`: `primaryContainer` in Light / `secondaryContainer` in Dark.
- `Given` vs `Normal`: `22.sp`/`Bold` vs `20.sp`/`Medium` everywhere (including when selected/identical).
- `Candidate` mini-grid: 3×3 fixed slots `1..9`, `9.sp` `tnum`, emphasizing digits matching the selected cell's value in `primary` / bold.
- `SudokuKeypad`: 5 + 4 ergonomic rows, `52.dp` min height, `14.dp` radius, `2.dp` bottom tactile lip in Normal mode, dashed border + mono digits in Candidate mode, `0.6f` alpha when in `completedDigits`.
- `TouchIconButton`: guarantees at least `48×48.dp` clickable hit box even when visible frame is `40.dp` or `36.dp`.

- [ ] **Step 4: Run test and compile check**

Run: `./gradlew :composeApp:testDebugUnitTest --tests "com.gridline.app.ui.TimeFormatterTest" :composeApp:compileDebugKotlinAndroid`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add composeApp/src/commonMain/kotlin/com/gridline/app/ui composeApp/src/commonTest/kotlin/com/gridline/app/ui/TimeFormatterTest.kt
git commit -m "add reusable ui components, sudoku board, keypad, and time formatter"
```

---

### Task 8: Screens, Modals, App Host & Android Lifecycle Wiring

**Files:**
- Create: `composeApp/src/commonMain/kotlin/com/gridline/app/ui/home/HomeScreen.kt`
- Create: `composeApp/src/commonMain/kotlin/com/gridline/app/ui/game/GameScreen.kt`
- Create: `composeApp/src/commonMain/kotlin/com/gridline/app/ui/stats/StatsScreen.kt`
- Create: `composeApp/src/commonMain/kotlin/com/gridline/app/ui/settings/SettingsScreen.kt`
- Create: `composeApp/src/commonMain/kotlin/com/gridline/app/App.kt`
- Modify: `composeApp/src/androidMain/kotlin/com/gridline/app/MainActivity.kt`

**Interfaces:**
- Consumes: `PuzzleGenerator`, `SeedCodec`, `GridlineRepository`, `StatsCalculator`, `GameUiState`, `GameReducer`, `PlatformSharer`, `PlatformSoundPlayer`, `GridlineTheme`, all Task 7 components
- Produces:
  - `@Composable fun HomeScreen(...)`
  - `@Composable fun GameScreen(...)`
  - `@Composable fun StatsScreen(...)`
  - `@Composable fun SettingsScreen(...)`
  - `@Composable fun GridlineApp(storage: KeyValueStorage, sharer: PlatformSharer, soundPlayer: PlatformSoundPlayer, onRegisterBackgroundHook: ((() -> Unit) -> Unit))`

- [ ] **Step 1: Implement `HomeScreen.kt`**

Brand header (`GridlineLogoMark` + `"Gridline"` + `"Focused daily Sudoku"`), conditional **Game in progress** resume card (hidden when `activeGame == null`; shows difficulty badge, `"{filled} of 81 cells filled"`, tabular timer, progress bar, `Continue` button), **New Game** header + compact `#` **Enter Seed** `TouchIconButton` (`48.dp` hit area), 3-column `Easy` / `Medium` / `Hard` cards, bottom `Stats & History` and `Settings` nav buttons. Include **Enter Seed** dialog (auto-uppercase/trim, live feedback: format hint / valid / `"Already completed in MM:SS — you can still replay it."` using `StatsCalculator.originalCompletionSeconds` / error) and **Replace active game?** alert dialog.

- [ ] **Step 2: Implement `GameScreen.kt`**

Top bar (`Back`, difficulty title, tappable `Timer + Pause` pill, `Share`, `Settings` — **no seed code in header**), `SudokuBoard`, inline banner slot (`HintBoardHasErrors` / `FullBoardWithErrors`) + clean-check toast, `UtilityActionRow`, `InputModeToggle`, `SudokuKeypad`. Modals:
- **Opaque full-screen Pause overlay** (solid `background` surface covering 100% of screen/board, difficulty + elapsed time + `Resume Puzzle`).
- **Manual Check** dialog (`Check Cell` disabled when `!state.canCheckSelectedCell`, `Check Row`, `Check Column`, `Check 3×3 Box`).
- **Share Puzzle** dialog (**seed code only — NO link row**; displays canonical seed, `Copy` using `LocalClipboardManager` with `"Copied"` feedback, and `Share` invoking `PlatformSharer.shareText("Try this ${difficulty.label} Gridline Sudoku puzzle: $seed", "Share Gridline Puzzle")`).
- **Puzzle Complete** modal (calm `"Puzzle complete"`, difficulty badge, `Personal best` badge if `isPersonalBest` OR subtle `Replay` badge if `isReplay`, final time card, `"{hints} hint(s) · {mistakes} mistake(s)"`, `Share`, `New Puzzle`, `Back to Home`).

- [ ] **Step 3: Implement `StatsScreen.kt` and `SettingsScreen.kt`**

- `StatsScreen`: `All` / `Easy` / `Medium` / `Hard` pill tabs, 3 summary cards (`Completed`, `Best Time`, `Average` — showing `"--:--"` when null), history list (difficulty badge, date, subtle `Replay` badge when `isReplay`, `"Clean solve"` or hints/mistakes summary, mono time), empty state (`"No completed puzzles yet"`). Row tap opens dialog showing canonical seed with `Share Seed` and `Play Seed Again`.
- `SettingsScreen`: Grouped cards for **Board Highlights** (`Highlight Row`, `Highlight Column`, `Highlight 3×3 Box`, `Highlight Identical Numbers`), **Assist & Checking** (`Auto-check Mistakes`, `Auto-remove Candidates` — copy uses `"candidates"`), **Feedback & Appearance** (`Sound on Completion`, `Haptic Feedback`, `Theme` segmented pill: `System` / `Light` / `Dark`).

- [ ] **Step 4: Implement `App.kt` and wire `MainActivity.kt`**

- Manage route state (`HOME`, `GAME`, `STATS`, `SETTINGS`), `settings`, `history`, `seenSeeds`, `gameState`, plus `isModalOpen` tracking to auto-pause Share / Manual Check dialogs and `SETTINGS` navigation from `GAME`.
- Run a `LaunchedEffect(gameState?.isTimerRunning)` coroutine ticking `GameReducer.tickSecond` every `1000L` ms.
- Persist `active_game.json` on state changes (skipping after completion, where `clearActiveGame()` runs + `history.json` updates + chime plays if `settings.soundOnCompletion` + haptic `LongPress`/`Confirm` if `settings.hapticFeedback`).
- Generate puzzles off the main thread (`Dispatchers.Default`) with a subtle non-jarring busy state so taps stay smooth.
- Wire `MainActivity`: create `PlatformStorage`, `PlatformSharer`, `PlatformSoundPlayer`, pass `onStop`/`onPause` background callback to pause timer + save immediately, release `soundPlayer` in `onDestroy`, apply `WindowInsets.systemBars` and Android system back handler (`BackHandler`) per route.

- [ ] **Step 5: Run full unit test suite and debug build**

Run: `./gradlew :composeApp:testDebugUnitTest :composeApp:assembleDebug`
Expected: `BUILD SUCCESSFUL` with all unit tests passing.

- [ ] **Step 6: Commit**

```bash
git add composeApp/src/commonMain/kotlin/com/gridline/app/ui composeApp/src/commonMain/kotlin/com/gridline/app/App.kt composeApp/src/androidMain/kotlin/com/gridline/app/MainActivity.kt
git commit -m "implement all screens, modals, app state host, and android lifecycle wiring"
```

---

### Task 9: Final Verification, Copy Audit & Emulator/Device Check

**Files:**
- Modify: any file needing layout/contrast polish discovered during verification

- [ ] **Step 1: Verify copy & terminology rules**

Run: `grep -rniE "pencil mark|gridline\.app" composeApp/src docs/ || echo "CLEAN"` *(also verify no external puzzle brand names appear in source, docs, or assets)*
Expected: `CLEAN` (zero matches)

- [ ] **Step 2: Run clean unit tests + debug APK build**

Run: `./gradlew clean :composeApp:testDebugUnitTest :composeApp:assembleDebug`
Expected: `BUILD SUCCESSFUL`

- [ ] **Step 3: Check connected Android device / emulator & verify key states**

Run `adb devices`. If an emulator or device is available, install `composeApp/build/outputs/apk/debug/composeApp-debug.apk`, launch `com.gridline.app/.MainActivity`, and visually inspect Light & AMOLED Dark modes, `360dp` narrow viewport (via `wm size` if using emulator, restoring afterward), Home (empty & resume), Enter Seed, Game Board (9-candidate cell, Hint, Error, Selected Given vs Normal), opaque Pause, Manual Check, Share dialog (confirm no link row), Completion modal, Stats & History (with a replay badge check), and Settings. Fix any clipping, overlap, or contrast issues found, then re-run Step 2.

- [ ] **Step 4: Commit any polish fixes (if any)**

```bash
git status
# commit only changed files if polish fixes were made
```
