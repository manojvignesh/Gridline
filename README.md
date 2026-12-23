<div align="center">
  <img src="docs/assets/banner.jpg" alt="Gridline — Focused, offline-first Sudoku." width="100%" />

  <br /><br />

  <h1>
    <img src="docs/assets/logo.png" alt="Gridline logo" width="32" align="absmiddle" />
    Gridline
  </h1>

  <p>
    <strong>Focused, offline-first Sudoku powered by Kotlin Multiplatform.</strong><br />
    Deterministic seeds, logical grading, tactile Material 3 ergonomics, and true-black AMOLED Dark mode.
  </p>

  <!-- GitHub Status Badges -->
  <p>
    <a href="https://github.com/manojvignesh/Gridline/actions/workflows/ci.yml">
      <img src="https://img.shields.io/github/actions/workflow/status/manojvignesh/Gridline/ci.yml?branch=main&style=for-the-badge&logo=githubactions&label=CI&labelColor=0B0C12" alt="CI status" />
    </a>
    <a href="https://github.com/manojvignesh/Gridline/releases/latest">
      <img src="https://img.shields.io/github/v/release/manojvignesh/Gridline?style=for-the-badge&logo=github&color=0037B0&labelColor=0B0C12" alt="Latest release" />
    </a>
    <a href="https://github.com/manojvignesh/Gridline/stargazers">
      <img src="https://img.shields.io/github/stars/manojvignesh/Gridline?style=for-the-badge&logo=github&color=0037B0&labelColor=0B0C12" alt="GitHub stars" />
    </a>
    <a href="https://github.com/manojvignesh/Gridline/issues">
      <img src="https://img.shields.io/github/issues/manojvignesh/Gridline?style=for-the-badge&color=904D00&labelColor=0B0C12" alt="GitHub issues" />
    </a>
    <a href="https://github.com/manojvignesh/Gridline/commits/main">
      <img src="https://img.shields.io/github/last-commit/manojvignesh/Gridline?style=for-the-badge&color=434655&labelColor=0B0C12" alt="Last commit" />
    </a>
    <a href="LICENSE">
      <img src="https://img.shields.io/badge/License-MIT-146C2E?style=for-the-badge&labelColor=0B0C12" alt="MIT License" />
    </a>
  </p>

  <!-- Tech Stack Badges -->
  <p>
    <img src="https://img.shields.io/badge/Kotlin_Multiplatform-2.1-7F52FF?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin Multiplatform 2.1" />
    <img src="https://img.shields.io/badge/Compose_Multiplatform-1.7-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white" alt="Compose Multiplatform 1.7" />
    <img src="https://img.shields.io/badge/Material_3-Adaptive-0037B0?style=flat-square&logo=materialdesign&logoColor=white" alt="Material 3" />
    <img src="https://img.shields.io/badge/Android-API_24%2B-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android API 24+" />
    <img src="https://img.shields.io/badge/100%25_Offline-No_Ads_or_Tracking-146C2E?style=flat-square" alt="100% Offline" />
    <img src="https://img.shields.io/badge/License-MIT-434655?style=flat-square" alt="MIT License" />
  </p>

  <p>
    <a href="#why-gridline">Why Gridline?</a> •
    <a href="#app-showcase">Showcase</a> •
    <a href="#core-features--gameplay">Features</a> •
    <a href="#brand-palette">Palette</a> •
    <a href="#deterministic-seed-engine">Seed Engine</a> •
    <a href="#architecture">Architecture</a> •
    <a href="#getting-started">Getting Started</a> •
    <a href="#roadmap">Roadmap</a>
  </p>
</div>

---

## Why Gridline?

Most mobile Sudoku apps trade calm focus for pop-up ads, coin economies, noisy gamification, and mystery puzzle packs you can never share or reproduce.

**Gridline** strips Sudoku back to crisp typography, tactile input, and a pure deterministic engine:

| | Typical Sudoku Apps | **Gridline** |
| :--- | :--- | :--- |
| **Focus & Privacy** | Ads, accounts, streak pressure, telemetry | **100% offline & ad-free** — zero network permissions |
| **Reproducibility** | Opaque puzzle databases | **Deterministic `v1` seeds** (e.g. `M-8Q3X7T`) reproduce identical boards across devices |
| **Difficulty Quality** | Clue-count guesses with unfair stalls | **Logical grader** verifies unique solutions and classifies by human solving techniques |
| **Dark Mode** | Washed-out dark grey | **True-black `#000000` AMOLED Dark** alongside a crisp `#F7F9FC` Light canvas |
| **Candidate Input** | Fiddly buttons & accidental taps | Distinct **Normal / Candidate** sliding toggle with dashed-outline keypad & optional **Auto Candidates** |
| **Architecture** | Platform-locked monolith | **Kotlin Multiplatform + Compose** core ready for future iOS support |

---

## App Showcase

| Home (Light) | Game & Auto Candidates (Light) | Game & Auto Candidates (AMOLED Dark) |
| :---: | :---: | :---: |
| <img src="docs/assets/home-light.png" alt="Gridline Home screen in Light mode showing resume card, difficulty selector, Stats & History, and Settings" width="250" /> | <img src="docs/assets/game-light.png" alt="Gridline gameplay screen in Light mode with Auto Candidates, Hint highlight, and remaining digit counts" width="250" /> | <img src="docs/assets/game-dark.png" alt="Gridline gameplay screen in true-black AMOLED Dark mode with Auto Candidates and Hint highlight" width="250" /> |

| Candidate Mode (Light) | Settings (AMOLED Dark) |
| :---: | :---: |
| <img src="docs/assets/candidate-light.png" alt="Gridline Candidate input mode with dashed keypad outline, matching number highlight, and error indicator" width="250" /> | <img src="docs/assets/settings-dark.png" alt="Gridline Settings screen in true-black AMOLED Dark mode with highlight, assist, sound, haptic, and theme controls" width="250" /> |

---

## Core Features & Gameplay

- **Three Graded Difficulties** — **Easy** (singles, 36–44 clues), **Medium** (balanced, 30–36 clues), and **Hard** (deep logic, 24–31 clues), each carved with 180° rotational symmetry and verified for a unique solution.
- **Normal & Candidate Input** — Switch effortlessly with the animated sliding toggle. **Candidate** mode transforms the keypad with a dashed cobalt outline so you never confuse notes with committed **Normal** entries.
- **Auto Candidates (Settings)** — Optional toggle in **Settings → Assist & Checking** that displays legal candidates and automatically keeps them updated as you place digits.
- **Show Remaining Count (Settings)** — Optional keypad sub-labels displaying how many of each digit remain unplaced on the board.
- **Configurable Highlights** — Independently toggle **Highlight Row**, **Highlight Column**, **Highlight 3×3 Box**, and **Highlight Identical Numbers** to match your preferred reading style.
- **Auto-check & 4-Scope Manual Check** — Optionally flag incorrect **Normal** entries as you play, or invoke **Check** manually against the current **Cell**, **Row**, **Column**, or **3×3 Box**.
- **Smart Hints** — Logical solver hints highlight the next solvable cell without spoiling the rest of the board.
- **Replay-Safe Stats & History** — Tracks completion counts, best times, averages, and saved **Seeds** filtered by difficulty. Replaying a seed won't silently inflate your solved history.
- **Calm Sound & Haptics** — Subtle tap feedback and a warm completion chime (`completion_chime.wav`), each independently toggleable.
- **Share & Play by Seed** — Share your current puzzle **Seed** from the Game bar or enter any `E-`, `M-`, or `H-` seed from Home's `#` button to load the exact same board.

---

## Brand Palette

Gridline uses a restrained, high-contrast Cobalt & Alabaster palette in Light mode and a true-black `#000000` canvas in AMOLED Dark mode (`GridlineColors.kt`):

| Role | Light | Light Hex | AMOLED Dark | Dark Hex |
| :--- | :---: | :--- | :---: | :--- |
| **Background / Surface** | ![#F7F9FC](https://img.shields.io/badge/-%23F7F9FC-F7F9FC?style=flat-square) | `#F7F9FC` | ![#000000](https://img.shields.io/badge/-%23000000-000000?style=flat-square) | `#000000` |
| **Primary (Cobalt)** | ![#0037B0](https://img.shields.io/badge/-%230037B0-0037B0?style=flat-square) | `#0037B0` | ![#B7C4FF](https://img.shields.io/badge/-%23B7C4FF-B7C4FF?style=flat-square) | `#B7C4FF` |
| **Primary Container** | ![#DCE1FF](https://img.shields.io/badge/-%23DCE1FF-DCE1FF?style=flat-square) | `#DCE1FF` | ![#1D4ED8](https://img.shields.io/badge/-%231D4ED8-1D4ED8?style=flat-square) | `#1D4ED8` |
| **Tertiary / Hint (Amber)** | ![#904D00](https://img.shields.io/badge/-%23904D00-904D00?style=flat-square) | `#904D00` | ![#FFB77D](https://img.shields.io/badge/-%23FFB77D-FFB77D?style=flat-square) | `#FFB77D` |
| **Error (Crimson)** | ![#BA1A1A](https://img.shields.io/badge/-%23BA1A1A-BA1A1A?style=flat-square) | `#BA1A1A` | ![#FFB4AB](https://img.shields.io/badge/-%23FFB4AB-FFB4AB?style=flat-square) | `#FFB4AB` |
| **Success (Emerald)** | ![#146C2E](https://img.shields.io/badge/-%23146C2E-146C2E?style=flat-square) | `#146C2E` | ![#7DDC92](https://img.shields.io/badge/-%237DDC92-7DDC92?style=flat-square) | `#7DDC92` |
| **Card / Container Low** | ![#F0F2FA](https://img.shields.io/badge/-%23F0F2FA-F0F2FA?style=flat-square) | `#F0F2FA` | ![#0B0C12](https://img.shields.io/badge/-%230B0C12-0B0C12?style=flat-square) | `#0B0C12` |

Typography pairs **Manrope** (display & UI headings), **Commissioner** (body & labels), and **Red Hat Mono** (tabular timers, digits, and **Seeds**).

---

## Deterministic Seed Engine

Every board in Gridline is generated on-device in pure Kotlin from a short 8-character **Seed** (e.g. `E-4M9K2P`, `M-8Q3X7T`, `H-7K2M9Q`) using an unambiguous 32-character alphabet (`23456789ABCDEFGHJKLMNPQRSTUVWXYZ`).

```mermaid
flowchart TD
    Seed["Canonical Seed\n(e.g. M-8Q3X7T)"] --> Prefix["Prefix with Engine Version\n&quot;v1:&quot; + seed"]
    Prefix --> Hash["FNV-1a 64-bit Hash\n(SeedCodec.hashToSeed)"]
    Hash --> PRNG["SplitMix64 PRNG\n(Explicit ULong • unbiased nextInt)"]
    PRNG --> Solve["Generate Full Solved Grid\n(SudokuSolver.solveFirst)"]
    Solve --> Carve["180° Symmetric Carving\n(MRV countSolutions == 1)"]
    Carve --> Grade["Logical Solver Grader\n(Singles, Locked Candidates,\nPairs, Triples, X-Wing)"]
    Grade --> Result["Identical Board Across Devices\n(Frozen v1 golden-seed invariant)"]
```

The `v1` engine output is locked by `goldenSeeds_matchFrozenV1Output` in `PuzzleGeneratorTest.kt` so shared **Seeds** always generate the exact same **Givens** and **Solution**.

---

## Architecture

All engine math, game state reduction, persistence logic, theming, and Compose screens live inside `composeApp/src/commonMain`. Only three minimal `expect`/`actual` contracts bind to the host OS:

```mermaid
flowchart LR
    subgraph Common["composeApp/src/commonMain (Kotlin Multiplatform)"]
        direction TB
        Engine["engine/\nSeedCodec • SplitMix64\nSudokuSolver • LogicalSolver\nPuzzleGenerator"]
        Domain["domain/\nModels • GameState\nGameReducer • StatsCalculator"]
        Data["data/\nGridlineRepository\n(JSON Persistence)"]
        UI["ui/ & theme/\nHome • Game • Stats • Settings\nCobalt Light & AMOLED Dark"]
        Contracts["platform/PlatformContracts.kt\nPlatformStorage • PlatformSharer\nPlatformSoundPlayer"]
        UI --> Domain
        UI --> Data
        UI --> Contracts
        Data --> Contracts
        Domain --> Engine
    end

    subgraph Android["androidMain (Ships Today)"]
        Main["MainActivity\n(Edge-to-edge host)"]
        AImpl["SharedPreferences • Intent Share\nMediaPlayer (completion_chime.wav)"]
    end

    subgraph FutureIOS["iosMain (Roadmap)"]
        IHost["SwiftUI / Compose Host"]
        IImpl["NSUserDefaults • UIActivityViewController\nAVAudioPlayer"]
    end

    Main --> UI
    AImpl --> Contracts
    IHost -.-> UI
    IImpl -.-> Contracts
```

---

## Project Structure

```text
Gridline/
├── composeApp/
│   ├── build.gradle.kts              # KMP + Android config & CI/local release signing
│   ├── proguard-rules.pro            # R8 / ProGuard rules for release shrinking
│   └── src/
│       ├── commonMain/
│       │   ├── composeResources/font/ # Manrope, Commissioner & Red Hat Mono
│       │   └── kotlin/com/gridline/app/
│       │       ├── App.kt            # Root navigation & state wiring
│       │       ├── engine/           # Deterministic v1 generator, solver & grader
│       │       ├── domain/           # Immutable state, reducer, models & stats math
│       │       ├── data/             # Local JSON repository
│       │       ├── platform/         # expect/actual contracts (storage, share, sound)
│       │       ├── theme/            # Light & AMOLED Dark Material 3 tokens & typography
│       │       └── ui/               # Home, Game, Stats, Settings & shared components
│       ├── androidMain/              # MainActivity, actual impls, adaptive icon & chime
│       └── commonTest/               # Engine, golden-seed, reducer, repo & formatter tests
├── docs/
│   ├── assets/                       # Logo & verified Light / Dark screenshots
│   ├── superpowers/                  # Design spec & implementation plan
│   └── ux-handoff.md                 # Visual craft & interaction handoff notes
├── scripts/
│   ├── verify.sh                     # Runs unit tests + debug APK build
│   ├── build_release.sh              # Runs unit tests + R8 release APK build
│   ├── bump_version.sh               # Updates gradle.properties versionName/versionCode
│   └── next_release_tag.sh           # Computes next semver tag
├── .github/
│   ├── PULL_REQUEST_TEMPLATE.md
│   └── workflows/                    # ci.yml & release.yml
├── gradle.properties                 # Single source of truth for versionName/versionCode
├── AGENTS.md                         # Contributor & coding agent guidelines
└── LICENSE                           # MIT License
```

---

## Getting Started

### Prerequisites
- **JDK 21** (e.g., `brew install openjdk@21`)
- **Android SDK** (`compileSdk 36`, `minSdk 24`)
- **Android Studio** (or CLI tools + emulator/device)

### Build & Run

```bash
# Clone the repository
git clone https://github.com/manojvignesh/Gridline.git
cd Gridline

# Run all unit tests & build the debug APK
./scripts/verify.sh

# Install the debug APK on a connected device or emulator
adb install -r composeApp/build/outputs/apk/debug/Gridline-v0.2.1-debug.apk

# Build the minified & shrunk release APK
./scripts/build_release.sh
```

> **Note:** Local release builds automatically check for `ANDROID_KEYSTORE_*` environment variables, then fall back to a gitignored `keystore.properties` file (`storeFile`, `storePassword`, `keyAlias`, `keyPassword`), and finally fall back to the debug signing key so local builds stay installable out of the box.

---

## Roadmap

- [x] Frozen `v1` deterministic seed engine (`FNV-1a` + `SplitMix64` + MRV carving + logical grader)
- [x] Core gameplay with Normal / Candidate input, Undo / Redo, Erase, Hints & 4-scope Manual Check
- [x] Settings: configurable highlights, Auto-check, Auto Candidates, Show Remaining Count, sound & haptics
- [x] Light & true-black `#000000` AMOLED Dark themes with adaptive launcher icon
- [x] Replay-safe Stats & History with seed playback & sharing
- [x] GitHub Actions CI (`ci.yml`) & automated tagged release APKs (`release.yml`)
- [ ] **Explain Hint** — concise step-by-step rationale for the suggested move
- [ ] **Reveal Actions** — explicit Reveal Cell / Puzzle controls with clear confirmation
- [ ] **Deep-Link Seed Sharing** — open shared puzzle links directly into Gridline
- [ ] **iOS Target (`iosMain`)** — reusing `commonMain` with SwiftUI/Compose host & native `actual` hooks

---

## Contributing & Releases

`main` is protected as **PR-only**:

1. Branch off `main`, make your changes, and run `./scripts/verify.sh`.
2. Open a Pull Request — `.github/workflows/ci.yml` runs all unit tests, builds the debug APK, and uploads `gridline-debug-apk` as a 14-day artifact.
3. When cutting a release, bump the version in `gradle.properties` using `./scripts/bump_version.sh vX.Y.Z`. Merging to `main` triggers `.github/workflows/release.yml`, skips if tag `vX.Y.Z` already exists, builds `Gridline-vX.Y.Z-release.apk`, and publishes a GitHub Release with auto-generated notes.

### Release Signing Secrets

Configure these optional repository secrets in GitHub (**Settings → Secrets and variables → Actions**) for signed release APKs:

| Secret | Description |
| :--- | :--- |
| `ANDROID_KEYSTORE_BASE64` | Base64-encoded `.jks` / `.keystore` file |
| `ANDROID_KEYSTORE_PASSWORD` | Keystore password |
| `ANDROID_KEY_ALIAS` | Signing key alias |
| `ANDROID_KEY_PASSWORD` | Signing key password |

Before sending a PR, please review [AGENTS.md](AGENTS.md) — especially the **Frozen `v1` Deterministic Engine** invariant and terminology standards.

---

<div align="center">
  <img src="docs/assets/logo.png" alt="Gridline logo" width="48" />
  <br />
  <p>
    Built with Kotlin Multiplatform &amp; Compose Multiplatform.<br />
    If you enjoy <strong>Gridline</strong>, consider giving the repo a ⭐!
  </p>
  <a href="https://github.com/manojvignesh/Gridline/stargazers">
    <img src="https://img.shields.io/github/stars/manojvignesh/Gridline?style=social" alt="Star Gridline on GitHub" />
  </a>
</div>
