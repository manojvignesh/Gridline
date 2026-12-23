# Gridline — Agent Guidelines

## Frozen `v1` Deterministic Engine
- **Never alter `v1` puzzle generation semantics** in `composeApp/src/commonMain/kotlin/com/gridline/app/engine/`:
  - `SeedCodec.kt` (`"v1:<canonicalSeed>"` FNV-1a 64-bit hash, 32-char unambiguous alphabet)
  - `SplitMix64.kt` (explicit 64-bit unsigned arithmetic, zero modulo bias)
  - `SudokuSolver.kt` (MRV unique-solution backtracking)
  - `LogicalSolver.kt` (logical grader & hint finder)
  - `PuzzleGenerator.kt` (180° symmetric carving & tier grading)
- **Golden-seed invariant**: `goldenSeeds_matchFrozenV1Output` in `PuzzleGeneratorTest.kt` locks exact `givens` and `solution` strings for `v1`. Do not edit those expectations to make a change pass. If generator output must ever change, introduce a new version prefix (e.g., `v2:`) while keeping `v1:` reproducible.

## Terminology & Copy
- Use exact Gridline terms consistently in UI copy, strings, comments, and docs:
  - **`Normal`** (committed digits) — never other generic synonyms
  - **`Candidate`** (notes inside a cell) — never `"pencil mark"`
  - **`Seed`** (e.g. `M-8Q3X7T`) — reproducible board code
  - **`Given`** (immutable starting clue)
- Keep seeds out of visual clutter: surface them intentionally in Game share actions, Home's Seed dialog (`#`), and Stats & History records—not stamped across gameplay chrome.
- Never reference external puzzle publications or placeholder domains in app copy or docs.

## Visual & Theme Standards
- Respect both **Light** (`#F7F9FC` alabaster canvas, `#0037B0` cobalt primary) and **true-black AMOLED Dark** (`#000000` background/surface, `#B7C4FF` cobalt tint) palettes in `GridlineColors.kt`.
- Keep all platform-agnostic game logic, persistence schemas, themes, and Compose UI inside `composeApp/src/commonMain/`. Isolate OS-specific behavior behind the 3 `expect`/`actual` contracts in `platform/PlatformContracts.kt` (`PlatformStorage`, `PlatformSharer`, `PlatformSoundPlayer`).

## Git, PR & Release Workflow
- **`main` is PR-only**: never push directly to `main`. Create a feature/fix branch, commit changes, and open a Pull Request into `main`.
- **CI check**: every PR to `main` runs `.github/workflows/ci.yml` (`./scripts/verify.sh`). Wait for it to pass before merging.
- **Automated releases**: `gradle.properties` (`gridline.versionName` and `gridline.versionCode`) is the single source of truth for app versioning. Bump both only when cutting a release (or run `./scripts/bump_version.sh vX.Y.Z`). `.github/workflows/release.yml` triggers only when `gradle.properties` changes on `main` (or via `workflow_dispatch`), skips if tag `v<versionName>` already exists, decodes optional signing secrets, runs `./scripts/build_release.sh`, and publishes `Gridline-<tag>-release.apk` with auto-generated notes. Never publish debug APKs in releases.

## Code & Testing
- Verify changes before committing:
  ```bash
  ./scripts/verify.sh
  ```
- Keep changes minimal and well-scoped. Avoid unrelated edits or unnecessary abstractions.
- Commit all changes after verification with a clear, concise commit message.
