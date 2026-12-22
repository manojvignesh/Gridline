# Gridline — UX & Design Handoff

## 1. Product Summary

**Gridline** is a clean, distraction-free mobile Sudoku app built Android-first with iOS planned later. It focuses on crisp daily play, reproducible seed-based puzzles that can be shared across devices, and lightweight personal stats and completion history.

- **Target platform:** Mobile portrait (Android phone primary; iOS later — respect safe areas, system back navigation, and standard mobile touch targets).
- **Framework:** Undecided (will be chosen after UX is finalized). Keep designs platform-neutral where possible.
- **Core tone:** Minimal, calm, high-legibility, ad-free, no clutter.

### Goals
- Instant, frictionless Sudoku play with unmistakable state feedback.
- Reproducible puzzles from short shareable seed codes (no repeat puzzles during normal play).
- Simple local stats and completion history for personal time tracking.
- Highly configurable visual assists (highlights, auto-check, auto-remove candidates, sound).

### Non-Goals (Do Not Design)
- No accounts, login, profiles, or cloud sync.
- No ads, subscriptions, coins, or shop screens.
- No global leaderboards, friends lists, or multiplayer.
- No move-by-move replay scrubber or heavy analytics dashboards (simple stats & history only).
- No chat, news feed, or daily challenge calendar required.

---

## 2. Information Architecture & Screens

The app is intentionally compact: **4 primary screens** plus **4 lightweight overlays/sheets**.

```text
Home / Start
 ├── Continue Game ────────────────► Game Screen
 ├── New Game (Easy / Medium / Hard) ► Game Screen
 ├── Enter Seed (sheet) ───────────► Game Screen
 ├── Stats & History ──────────────► Stats & History Screen
 └── Settings ─────────────────────► Settings Screen / Sheet

Game Screen
 ├── Pause (overlay)
 ├── Manual Check (sheet: Cell / Row / Column / Box)
 ├── Hint (in-place board highlight / warning banner)
 ├── Share Seed (native share sheet)
 └── Completion (modal / overlay)
```

---

## 3. Screen-by-Screen Requirements

### 3.1 Home / Start Screen
- **App title / branding:** Gridline
- **Resume card** *(only shown when an unfinished puzzle is saved)*:
  - Difficulty badge, elapsed timer, seed code, quick progress indicator (optional), and primary **Continue** action.
- **New Game section:**
  - Difficulty selector / buttons: **Easy**, **Medium**, **Hard**.
  - Starting a new game while one is in progress should trigger a brief confirmation dialog so progress isn't lost accidentally.
- **Enter Seed action:**
  - Opens a sheet/dialog where the user enters or pastes a seed code (e.g. `H-7K2M9Q`) to load that exact puzzle.
- **Secondary navigation:**
  - **Stats & History**
  - **Settings**

### 3.2 Game Screen *(Primary Screen)*
Optimized for one-handed phone play with generous tap targets on the 9×9 grid and number pad.

- **Top Bar:**
  - Back / Home button
  - Difficulty label + short seed code *(tappable to copy or share)*
  - Elapsed timer *(tappable to pause)* + Pause button
  - Share button *(opens native share sheet with seed code)*
  - Settings gear icon *(quick access without losing context)*
- **9×9 Sudoku Board:**
  - Clear visual separation between thin cell borders and thicker 3×3 box borders.
  - Supports **every cell visual state** listed in Section 4.
  - Tapping any cell selects it (including pre-filled cells, so identical-digit highlighting works).
- **Utility / Action Row:**
  - **Undo** *(and optional **Redo**)*
  - **Erase** *(clears the selected user-entered cell or its candidates)*
  - **Hint** *(highlights the next logically solvable empty cell; see Section 5.4)*
  - **Check** *(opens Manual Check sheet: Cell, Row, Column, Box)*
- **Input Mode Switch:**
  - Prominent toggle between **Normal** (answer entry) and **Candidate** (pencil marks).
  - The active mode must be unmistakable at a glance (not subtle).
- **Number Pad (`1`–`9`):**
  - Visually adapts to match **Normal** vs **Candidate** mode (e.g., bold solid digits vs smaller/outlined candidate digits).
  - Optional design enhancement: indicate or subtly dim digits where all 9 instances are placed (designer's call; do not hide whether mistakes exist).

### 3.3 Stats & History Screen
Keep this lightweight and scannable—no complex BI charts needed.

- **Difficulty Filter / Tabs:** All, Easy, Medium, Hard.
- **Summary Stats (per selected difficulty):**
  - Completed count
  - Best time
  - Average time
- **Completed Puzzle History List:**
  - Each row shows: Difficulty, Seed code, Completion time, Date completed, and compact indicators for Hints used / Mistakes flagged *(if > 0)*.
  - Tapping an entry lets the user **Share seed** or **Play seed again** (optional nice-to-have).
- **Empty State:** Friendly minimal message when no puzzles are completed yet.

### 3.4 Settings Screen / Sheet
Clean grouped list of toggles with short one-line descriptions.

| Setting | Type | Proposed Default |
|---|---|---|
| Highlight Row | Toggle | On |
| Highlight Column | Toggle | On |
| Highlight 3×3 Box | Toggle | On |
| Highlight Identical Numbers | Toggle | On |
| Auto-check Mistakes | Toggle | Off |
| Auto-remove Candidates | Toggle | On |
| Sound on Completion | Toggle | On |
| Theme *(optional)* | System / Light / Dark | System |
| Haptic Feedback *(optional)* | Toggle | On |

---

## 4. Overlays, Dialogs & Sheets

### 4.1 Enter Seed Sheet / Dialog
- Text input (auto-uppercased, tolerates leading/trailing whitespace or pasted text containing a seed).
- Inline validation for malformed/unsupported seed versions.
- Note if the seed matches a puzzle the user has already completed (still allow playing it).
- Primary button: **Start Puzzle**.

### 4.2 Manual Check Sheet / Menu
Triggered from the **Check** button on the Game Screen. Presents four clear choices:
- **Check Cell** *(disabled/hinted if selected cell is empty or a given)*
- **Check Row**
- **Check Column**
- **Check Box**

Feedback:
- Any wrong user-entered normal digits in the selected scope are visually flagged.
- If the checked scope has no mistakes, show brief, subtle positive feedback (e.g., toast/snackbar or brief tint).

### 4.3 Pause Overlay
- Covers/obscures the board so the player can't study it while the timer is stopped.
- Displays difficulty, elapsed time, and a prominent **Resume** button.

### 4.4 Completion Modal / Overlay
Shown immediately when the final cell is correctly filled (after stopping the timer and playing the completion sound if enabled).
- Celebratory yet calm tone (not childish or noisy).
- Displays:
  - Difficulty & Seed code
  - Final time *(with a subtle badge if it's a new personal best for that difficulty)*
  - Hints used / Mistakes flagged summary
- Actions:
  - **Share Seed**
  - **New Puzzle** (same difficulty or pick difficulty)
  - **Back to Home**

### 4.5 Replace Active Game Confirmation
- Shown when starting a new puzzle or loading a seed while an unfinished game exists.
- Clearly states that current progress will be replaced. Actions: **Cancel** / **Start New**.

---

## 5. Board Visual States & Interaction Rules

### 5.1 Cell Visual States
Every cell combination must remain legible and accessible (avoid relying *only* on subtle red/green hue differences).

1. **Empty cell**
2. **Given (pre-filled) digit** — visually distinct from user-entered digits (e.g., heavier weight or distinct ink tone); cannot be edited or erased.
3. **User-entered Normal digit** — editable; distinct ink from givens.
4. **Incorrect Normal digit** *(flagged by Auto-check or Manual check)* — clear error treatment (color + secondary cue such as dot/triangle/corner mark or strike accent so colorblind players see it clearly).
5. **Candidate (pencil mark) digits** — miniature 3×3 grid inside the cell (`1`–`9` in fixed positions).
6. **Selected cell** — strongest focus highlight.
7. **Peer highlight** — softer background tint for cells in the same **row**, **column**, and/or **3×3 box** (each independently toggleable).
8. **Identical digit highlight** — distinct highlight for cells containing the same Normal digit as the selected cell *(and optionally matching candidate digit highlight, designer's call)*.
9. **Hint highlight** — distinct accent border/glow marking the next logically solvable empty cell without revealing its digit.

### 5.2 Mode & Input Behavior
- **Normal mode:** Tapping a number enters it in the selected editable cell. Tapping the same number clears it. Replacing a digit overwrites it.
- **Candidate mode:** Tapping a number toggles that candidate on/off in the cell's 3×3 mini-grid (no effect if the cell has a Normal digit, or clears/replaces—recommend keeping it simple: disabled on filled Normal cells).
- **Undo / Redo:** Tracks both Normal and Candidate changes, including restoring any candidates that were auto-removed by a Normal entry.

### 5.3 Auto-remove Candidates & Auto-check Interaction
- **Auto-check ON:** Placing a Normal digit immediately flags it if wrong. Auto-remove clears that digit from candidates in the same **row, column, and 3×3 box only when the entry is correct**.
- **Auto-check OFF:** Wrong entries are not revealed automatically. Auto-remove clears that digit from candidates in the same **row, column, and 3×3 box on any Normal entry** so correctness is never leaked silently.
- Undoing a Normal entry restores the candidates that were removed by that entry.

### 5.4 Hint Behavior
- Finds and highlights the **next logically solvable empty cell** without filling in the digit.
- If the board currently contains an incorrect Normal entry that breaks deduction, show a brief inline message/banner instead of pointing at a misleading square (e.g., *"Fix an incorrect entry first, or use Check to find it"*).
- Clearing the hint highlight happens automatically when the player fills the hinted cell or requests another action.

### 5.5 Seeds & Non-Repeating Puzzles
- Each puzzle is generated deterministically from a short, versioned, human-typable seed code encoding difficulty + generator version (illustrative format: `E-4M9K2P`, `M-8Q3X7T`, `H-7K2M9Q`).
- Every generated puzzle has a **unique solution**.
- Played/completed seeds are stored locally so New Game skips previously seen seeds.
- Sharing outputs a short plain message containing the seed code (and difficulty) via the OS native share sheet.

### 5.6 Persistence & Lifecycle
- Active game state, candidates, highlights/hints count, undo history (optional across restarts), and timer auto-save continuously.
- Backgrounding the app pauses the timer automatically.

---

## 6. Design Decisions Left Open for UX

These are intentionally open so you can shape the look and feel:
- **Brand identity & color palette:** Light theme, dark theme, surface warmth (crisp white vs warm paper), and accent color.
- **Error / Hint / Selection / Identical-number differentiation:** Ensuring strong contrast and colorblind safety across overlapping states (e.g., selected cell + error + peer).
- **Typography:** Font pairing/numeral style (tabular lining numerals so digits don't jitter in timers and grid cells) and weight contrast between given vs entered vs candidate digits.
- **Game Screen control layout:** Exact placement and visual style of top bar, utility row (Undo/Erase/Hint/Check), Normal/Candidate switcher, and 1–9 keypad for comfortable thumb reach.
- **Seed display prominence:** Whether the seed code sits subtly in the top bar or inside an overflow/info header.
- **Completion & Stats visual polish:** Compact card hierarchy and whether to include subtle celebratory animation.

---

## 7. Key Edge Cases to Account For in Mockups
- Long elapsed timers (e.g. `1:42:08`).
- Cell with all 9 candidates entered at once (legibility at smaller phone widths, ~360 dp wide).
- Simultaneous overlapping highlights (e.g., identical digit inside a highlighted row/box, plus error flag).
- Small Android phone widths (360×640–360×800 dp) and tall phones with gesture navigation bar / display cutouts.
- Empty States: Home with no active game; Stats & History with zero completed games.
- Invalid seed input error state.
- Hint warning state when an error is already on the board.
