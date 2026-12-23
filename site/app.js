(function () {
  'use strict';

  const THEME_STORAGE_KEY = 'gridline-theme';
  const OPTIONS_STORAGE_KEY = 'gridline-demo-options-v1';
  const STATE_STORAGE_KEY = 'gridline-demo-state-v1';
  const FALLBACK_VERSION = 'v0.2.1';
  const RELEASES_API = 'https://api.github.com/repos/manojvignesh/Gridline/releases/latest';
  const MAX_HISTORY = 100;

  // Frozen v1 golden seeds (exact strings copied verbatim from PuzzleGeneratorTest.kt)
  const GOLDEN_SEEDS = {
    easy: {
      key: 'easy',
      label: 'Easy',
      seed: 'E-4M9K2P',
      meta: '36 Givens · Singles',
      givens:
        '000500100900701002126040807602004008040208060700600204304090621200106003001003000',
      solution:
        '437582196985761342126349857612974538543218769798635214354897621279156483861423975',
    },
    medium: {
      key: 'medium',
      label: 'Medium',
      seed: 'M-8Q3X7T',
      meta: '30 Givens · Hidden Pair',
      givens:
        '700005840508400000000000029230806015000000000950207068370000000000008604085900007',
      solution:
        '719625843528439176463781529237896415846153792951247368374562981192378654685914237',
    },
    hard: {
      key: 'hard',
      label: 'Hard',
      seed: 'H-7K2M9Q',
      meta: '26 Givens · Hidden Triple',
      givens:
        '010800005700000403000003020000018090090206010080950000060300000209000008500001040',
      solution:
        '913824675752169483846573921327418596495236817681957234164382759239745168578691342',
    },
  };

  const DEFAULT_OPTIONS = {
    highlightRow: true,
    highlightCol: true,
    highlightBox: true,
    highlightIdentical: true,
    autoCheckMistakes: true,
    autoCandidates: false,
    showRemainingCount: true,
    soundOnComplete: true,
  };

  function parseGrid(str) {
    const rows = [];
    for (let r = 0; r < 9; r++) {
      const row = [];
      for (let c = 0; c < 9; c++) {
        row.push(Number(str[r * 9 + c]));
      }
      rows.push(row);
    }
    return rows;
  }

  const PARSED_PUZZLES = {
    easy: {
      givens: parseGrid(GOLDEN_SEEDS.easy.givens),
      solution: parseGrid(GOLDEN_SEEDS.easy.solution),
    },
    medium: {
      givens: parseGrid(GOLDEN_SEEDS.medium.givens),
      solution: parseGrid(GOLDEN_SEEDS.medium.solution),
    },
    hard: {
      givens: parseGrid(GOLDEN_SEEDS.hard.givens),
      solution: parseGrid(GOLDEN_SEEDS.hard.solution),
    },
  };

  function emptyBoard() {
    return Array.from({ length: 9 }, () => Array(9).fill(0));
  }

  function cloneBoard(b) {
    return b.map((row) => row.slice());
  }

  function cloneMapOfArrays(obj) {
    const out = {};
    for (const [k, v] of Object.entries(obj || {})) {
      if (Array.isArray(v) && v.length > 0) out[k] = v.slice();
    }
    return out;
  }

  function firstEmptyCell(givens) {
    for (let r = 0; r < 9; r++) {
      for (let c = 0; c < 9; c++) {
        if (givens[r][c] === 0) return { r, c };
      }
    }
    return { r: 0, c: 0 };
  }

  function createInitialPuzzleState(tierKey) {
    const { givens } = PARSED_PUZZLES[tierKey] || PARSED_PUZZLES.hard;
    if (tierKey === 'hard') {
      const userEntries = emptyBoard();
      // Curated opening state on H-7K2M9Q: valid Normal entries + 1 natural conflict
      const seededNormals = [
        [0, 2, 3], [0, 4, 2],
        [1, 2, 2],
        [2, 0, 8], [2, 2, 6],
        [4, 0, 4], [4, 4, 3],
        [4, 6, 9], // intentional duplicate with Given 9 at [4,1] to showcase conflict dot
        [5, 0, 6], [5, 2, 1],
        [6, 2, 4], [6, 6, 7],
        [7, 1, 3], [7, 6, 1],
        [8, 2, 8],
      ];
      for (const [r, c, v] of seededNormals) {
        if (givens[r][c] === 0) userEntries[r][c] = v;
      }
      return {
        userEntries,
        candidates: {
          '0,6': [6, 7, 9],
          '0,7': [6, 7],
          '3,3': [4, 7],
          '3,6': [5, 6],
          '4,8': [7],
        },
        autoCandidateExcluded: {},
        manualErrorCells: [],
        selected: { r: 3, c: 6 },
        hintCell: { r: 3, c: 3 },
        elapsedSeconds: 0,
        paused: false,
        solved: false,
        undoStack: [],
        redoStack: [],
      };
    }
    return {
      userEntries: emptyBoard(),
      candidates: {},
      autoCandidateExcluded: {},
      manualErrorCells: [],
      selected: firstEmptyCell(givens),
      hintCell: null,
      elapsedSeconds: 0,
      paused: false,
      solved: false,
      undoStack: [],
      redoStack: [],
    };
  }

  // -------------------------------------------------------------------------
  // Safe Storage Helpers
  // -------------------------------------------------------------------------

  function loadOptions() {
    try {
      const raw = localStorage.getItem(OPTIONS_STORAGE_KEY);
      if (!raw) return { ...DEFAULT_OPTIONS };
      const parsed = JSON.parse(raw);
      if (!parsed || typeof parsed !== 'object') return { ...DEFAULT_OPTIONS };
      const next = { ...DEFAULT_OPTIONS };
      for (const k of Object.keys(DEFAULT_OPTIONS)) {
        if (typeof parsed[k] === 'boolean') next[k] = parsed[k];
      }
      return next;
    } catch (_) {
      return { ...DEFAULT_OPTIONS };
    }
  }

  function saveOptions() {
    try {
      localStorage.setItem(OPTIONS_STORAGE_KEY, JSON.stringify(options));
    } catch (_) {
      // Ignore storage errors in private browsing
    }
  }

  function isValidBoard(b) {
    if (!Array.isArray(b) || b.length !== 9) return false;
    return b.every(
      (row) =>
        Array.isArray(row) &&
        row.length === 9 &&
        row.every((v) => typeof v === 'number' && Number.isInteger(v) && v >= 0 && v <= 9)
    );
  }

  function sanitizeCellCoord(coord, fallback) {
    if (
      coord &&
      typeof coord.r === 'number' &&
      typeof coord.c === 'number' &&
      coord.r >= 0 &&
      coord.r < 9 &&
      coord.c >= 0 &&
      coord.c < 9
    ) {
      return { r: coord.r, c: coord.c };
    }
    return fallback;
  }

  function sanitizeCandidateMap(raw) {
    const out = {};
    if (!raw || typeof raw !== 'object') return out;
    for (const [k, arr] of Object.entries(raw)) {
      if (!/^[0-8],[0-8]$/.test(k) || !Array.isArray(arr)) continue;
      const clean = Array.from(
        new Set(arr.filter((v) => typeof v === 'number' && Number.isInteger(v) && v >= 1 && v <= 9))
      ).sort((a, b) => a - b);
      if (clean.length > 0) out[k] = clean;
    }
    return out;
  }

  function loadPersistedState() {
    const states = {
      easy: createInitialPuzzleState('easy'),
      medium: createInitialPuzzleState('medium'),
      hard: createInitialPuzzleState('hard'),
    };
    let activeTier = 'hard';
    try {
      const raw = localStorage.getItem(STATE_STORAGE_KEY);
      if (!raw) return { activeTier, states };
      const parsed = JSON.parse(raw);
      if (!parsed || typeof parsed !== 'object') return { activeTier, states };
      if (parsed.activeTier && PARSED_PUZZLES[parsed.activeTier]) {
        activeTier = parsed.activeTier;
      }
      if (parsed.states && typeof parsed.states === 'object') {
        for (const tierKey of ['easy', 'medium', 'hard']) {
          const s = parsed.states[tierKey];
          if (!s || typeof s !== 'object') continue;
          const base = states[tierKey];
          if (isValidBoard(s.userEntries)) {
            base.userEntries = cloneBoard(s.userEntries);
          }
          base.candidates = sanitizeCandidateMap(s.candidates);
          base.autoCandidateExcluded = sanitizeCandidateMap(s.autoCandidateExcluded);
          base.manualErrorCells = Array.isArray(s.manualErrorCells)
            ? Array.from(new Set(s.manualErrorCells.filter((k) => typeof k === 'string' && /^[0-8],[0-8]$/.test(k))))
            : [];
          base.selected = sanitizeCellCoord(s.selected, base.selected);
          base.hintCell = s.hintCell ? sanitizeCellCoord(s.hintCell, null) : null;
          base.elapsedSeconds =
            typeof s.elapsedSeconds === 'number' && Number.isFinite(s.elapsedSeconds) && s.elapsedSeconds >= 0
              ? Math.floor(s.elapsedSeconds)
              : 0;
          base.paused = Boolean(s.paused);
          base.solved = isPuzzleSolved(tierKey, base.userEntries);
        }
      }
    } catch (_) {
      // Ignore storage errors
    }
    return { activeTier, states };
  }

  function saveState() {
    try {
      const serialized = {};
      for (const tierKey of ['easy', 'medium', 'hard']) {
        const s = puzzleStates[tierKey];
        serialized[tierKey] = {
          userEntries: s.userEntries,
          candidates: s.candidates,
          autoCandidateExcluded: s.autoCandidateExcluded,
          manualErrorCells: s.manualErrorCells,
          selected: s.selected,
          hintCell: s.hintCell,
          elapsedSeconds: s.elapsedSeconds,
          paused: s.paused,
        };
      }
      localStorage.setItem(
        STATE_STORAGE_KEY,
        JSON.stringify({ activeTier: activeDemoTier, states: serialized })
      );
    } catch (_) {
      // Ignore storage errors
    }
  }

  function isPuzzleSolved(tierKey, userEntries) {
    const { givens, solution } = PARSED_PUZZLES[tierKey];
    for (let r = 0; r < 9; r++) {
      for (let c = 0; c < 9; c++) {
        const val = givens[r][c] || userEntries[r][c] || 0;
        if (val !== solution[r][c]) return false;
      }
    }
    return true;
  }

  // -------------------------------------------------------------------------
  // Application State
  // -------------------------------------------------------------------------

  const options = loadOptions();
  const initialLoaded = loadPersistedState();
  let activeDemoTier = initialLoaded.activeTier;
  const puzzleStates = initialLoaded.states;
  let demoMode = 'normal';
  let activeSeedCardKey = 'hard';
  let toastTimer = null;
  let tickInterval = null;

  function currentPuzzle() {
    return PARSED_PUZZLES[activeDemoTier];
  }

  function currentState() {
    return puzzleStates[activeDemoTier];
  }

  // DOM References
  const gridEl = document.getElementById('demo-sudoku-grid');
  const keypadEl = document.getElementById('demo-keypad');
  const seedLabelEl = document.getElementById('demo-seed-label');
  const timerEl = document.getElementById('demo-timer');
  const demoTierTabs = document.querySelectorAll('[data-demo-tier]');
  const pauseBtn = document.getElementById('demo-pause-btn');
  const iconPause = document.getElementById('demo-icon-pause');
  const iconPlay = document.getElementById('demo-icon-play');
  const pauseOverlay = document.getElementById('demo-pause-overlay');
  const resumeBtn = document.getElementById('demo-resume-btn');
  const optionsBtn = document.getElementById('demo-options-btn');
  const optionsPopover = document.getElementById('demo-options-popover');
  const optionSwitches = document.querySelectorAll('.option-switch[data-option]');
  const undoBtn = document.getElementById('demo-undo-btn');
  const redoBtn = document.getElementById('demo-redo-btn');
  const eraseBtn = document.getElementById('demo-erase-btn');
  const hintBtn = document.getElementById('demo-hint-btn');
  const checkBtn = document.getElementById('demo-check-btn');
  const checkPopover = document.getElementById('demo-check-popover');
  const checkMenuItems = document.querySelectorAll('[data-check-scope]');
  const resetBtn = document.getElementById('demo-reset-btn');
  const normalBtn = document.getElementById('demo-mode-normal');
  const candBtn = document.getElementById('demo-mode-candidate');
  const toastEl = document.getElementById('demo-toast');
  const completeBanner = document.getElementById('demo-complete');
  const completeText = document.getElementById('demo-complete-text');
  const liveStatus = document.getElementById('demo-live-status');
  const demoFrame = document.getElementById('demo-device-frame');

  const themeToggleBtn = document.getElementById('theme-toggle-btn');
  const themeToggleLabel = document.getElementById('theme-toggle-label');
  const themeIconMoon = document.getElementById('theme-icon-moon');
  const themeIconSun = document.getElementById('theme-icon-sun');
  const themeColorMeta = document.querySelector('meta[name="theme-color"]');

  function announce(msg) {
    if (liveStatus) liveStatus.textContent = msg;
  }

  function showToast(msg, tone) {
    if (!toastEl) return;
    toastEl.textContent = msg;
    toastEl.className = 'demo-toast' + (tone ? ` is-${tone}` : '');
    toastEl.hidden = false;
    announce(msg);
    if (toastTimer) clearTimeout(toastTimer);
    toastTimer = setTimeout(() => {
      toastEl.hidden = true;
    }, 2800);
  }

  // -------------------------------------------------------------------------
  // Theme Switcher (Light <-> AMOLED Dark, persisted in localStorage)
  // -------------------------------------------------------------------------

  function isDarkActive() {
    return document.documentElement.classList.contains('dark');
  }

  function syncThemeUI() {
    const dark = isDarkActive();
    themeToggleBtn.setAttribute('aria-pressed', String(dark));
    themeToggleBtn.setAttribute(
      'aria-label',
      dark ? 'Switch to Alabaster Light mode' : 'Switch to AMOLED Dark mode'
    );
    themeToggleLabel.textContent = dark ? 'Alabaster' : 'AMOLED';
    if (themeIconMoon) themeIconMoon.toggleAttribute('hidden', dark);
    if (themeIconSun) themeIconSun.toggleAttribute('hidden', !dark);
    if (themeColorMeta) themeColorMeta.setAttribute('content', dark ? '#000000' : '#F7F9FC');
  }

  function setTheme(dark) {
    document.documentElement.classList.toggle('dark', dark);
    try {
      localStorage.setItem(THEME_STORAGE_KEY, dark ? 'dark' : 'light');
    } catch (_) {
      // Ignore storage errors
    }
    syncThemeUI();
  }

  themeToggleBtn.addEventListener('click', () => {
    setTheme(!isDarkActive());
  });
  syncThemeUI();

  // -------------------------------------------------------------------------
  // Calm Completion Chime (Web Audio API soft major-third harmonic)
  // -------------------------------------------------------------------------

  function playCompletionChime() {
    if (!options.soundOnComplete) return;
    try {
      const AudioCtx = window.AudioContext || window.webkitAudioContext;
      if (!AudioCtx) return;
      const ctx = new AudioCtx();
      const now = ctx.currentTime;

      const notes = [
        { freq: 523.25, start: 0, dur: 0.7 },    // C5
        { freq: 659.25, start: 0.14, dur: 0.85 }, // E5 (major third)
      ];

      for (const note of notes) {
        const osc = ctx.createOscillator();
        const gain = ctx.createGain();
        osc.type = 'sine';
        osc.frequency.setValueAtTime(note.freq, now + note.start);

        gain.gain.setValueAtTime(0.0001, now + note.start);
        gain.gain.exponentialRampToValueAtTime(0.09, now + note.start + 0.03);
        gain.gain.exponentialRampToValueAtTime(0.0001, now + note.start + note.dur);

        osc.connect(gain);
        gain.connect(ctx.destination);
        osc.start(now + note.start);
        osc.stop(now + note.start + note.dur + 0.02);
      }

      setTimeout(() => {
        if (typeof ctx.close === 'function') ctx.close().catch(() => {});
      }, 1500);
    } catch (_) {
      // Ignore audio errors when blocked or unsupported
    }
  }

  // -------------------------------------------------------------------------
  // Timer
  // -------------------------------------------------------------------------

  function formatTime(totalSeconds) {
    const m = Math.floor(totalSeconds / 60);
    const s = totalSeconds % 60;
    return `${String(m).padStart(2, '0')}:${String(s).padStart(2, '0')}`;
  }

  function syncTimerUI() {
    const st = currentState();
    if (timerEl) timerEl.textContent = formatTime(st.elapsedSeconds);
    if (pauseBtn) {
      pauseBtn.setAttribute('aria-pressed', String(st.paused));
      pauseBtn.setAttribute('aria-label', st.paused ? 'Resume timer' : 'Pause timer');
      pauseBtn.setAttribute('title', st.paused ? 'Resume' : 'Pause');
    }
    if (iconPause) iconPause.toggleAttribute('hidden', st.paused);
    if (iconPlay) iconPlay.toggleAttribute('hidden', !st.paused);
    if (pauseOverlay) pauseOverlay.hidden = !st.paused;
  }

  function startTimerLoop() {
    if (tickInterval) return;
    tickInterval = setInterval(() => {
      if (document.hidden) return;
      const st = currentState();
      if (st.paused || st.solved) return;
      st.elapsedSeconds += 1;
      if (timerEl) timerEl.textContent = formatTime(st.elapsedSeconds);
      if (st.elapsedSeconds % 5 === 0) saveState();
    }, 1000);
  }

  function setPaused(paused) {
    const st = currentState();
    if (st.paused === paused) return;
    st.paused = paused;
    if (paused) closePopovers();
    syncTimerUI();
    saveState();
    announce(paused ? 'Board paused.' : 'Board resumed.');
  }

  pauseBtn.addEventListener('click', () => {
    setPaused(!currentState().paused);
  });

  if (resumeBtn) {
    resumeBtn.addEventListener('click', () => {
      setPaused(false);
      focusSelectedCell();
    });
  }

  // -------------------------------------------------------------------------
  // Undo / Redo Snapshot Stack
  // -------------------------------------------------------------------------

  function takeSnapshot(st) {
    return {
      userEntries: cloneBoard(st.userEntries),
      candidates: cloneMapOfArrays(st.candidates),
      autoCandidateExcluded: cloneMapOfArrays(st.autoCandidateExcluded),
      manualErrorCells: st.manualErrorCells.slice(),
      hintCell: st.hintCell ? { r: st.hintCell.r, c: st.hintCell.c } : null,
    };
  }

  function applySnapshot(st, snap) {
    st.userEntries = cloneBoard(snap.userEntries);
    st.candidates = cloneMapOfArrays(snap.candidates);
    st.autoCandidateExcluded = cloneMapOfArrays(snap.autoCandidateExcluded);
    st.manualErrorCells = snap.manualErrorCells.slice();
    st.hintCell = snap.hintCell ? { r: snap.hintCell.r, c: snap.hintCell.c } : null;
    st.solved = isPuzzleSolved(activeDemoTier, st.userEntries);
  }

  function pushHistory(st) {
    st.undoStack.push(takeSnapshot(st));
    if (st.undoStack.length > MAX_HISTORY) st.undoStack.shift();
    st.redoStack.length = 0;
  }

  function undo() {
    const st = currentState();
    if (st.paused || st.undoStack.length === 0) return;
    st.redoStack.push(takeSnapshot(st));
    const prev = st.undoStack.pop();
    applySnapshot(st, prev);
    renderAll();
    saveState();
    announce('Undid last move.');
  }

  function redo() {
    const st = currentState();
    if (st.paused || st.redoStack.length === 0) return;
    st.undoStack.push(takeSnapshot(st));
    const next = st.redoStack.pop();
    applySnapshot(st, next);
    renderAll();
    saveState();
    announce('Redid move.');
  }

  undoBtn.addEventListener('click', undo);
  redoBtn.addEventListener('click', redo);

  // -------------------------------------------------------------------------
  // Core Sudoku Calculations (pure: Auto Candidates NEVER uses solution!)
  // -------------------------------------------------------------------------

  function getVal(r, c) {
    const { givens } = currentPuzzle();
    const st = currentState();
    return givens[r][c] || st.userEntries[r][c] || 0;
  }

  function computeLegalCandidates(r, c) {
    const used = new Set();
    for (let i = 0; i < 9; i++) {
      used.add(getVal(r, i));
      used.add(getVal(i, c));
    }
    const br = Math.floor(r / 3) * 3;
    const bc = Math.floor(c / 3) * 3;
    for (let dr = 0; dr < 3; dr++) {
      for (let dc = 0; dc < 3; dc++) {
        used.add(getVal(br + dr, bc + dc));
      }
    }
    const list = [];
    for (let n = 1; n <= 9; n++) {
      if (!used.has(n)) list.push(n);
    }
    return list;
  }

  function getDisplayedCandidates(r, c) {
    const key = `${r},${c}`;
    const st = currentState();
    if (!options.autoCandidates) {
      return st.candidates[key] || [];
    }
    // Purely derived from givens + userEntries (NEVER consults solution!)
    const excluded = new Set(st.autoCandidateExcluded[key] || []);
    return computeLegalCandidates(r, c).filter((n) => !excluded.has(n));
  }

  function getFlaggedErrorCells() {
    const { givens, solution } = currentPuzzle();
    const st = currentState();
    const flagged = new Set(st.manualErrorCells);
    if (options.autoCheckMistakes) {
      for (let r = 0; r < 9; r++) {
        for (let c = 0; c < 9; c++) {
          if (givens[r][c] !== 0) continue;
          const val = st.userEntries[r][c];
          if (val !== 0 && val !== solution[r][c]) {
            flagged.add(`${r},${c}`);
          }
        }
      }
    }
    return flagged;
  }

  function hasAnyMistake() {
    const { givens, solution } = currentPuzzle();
    const st = currentState();
    for (let r = 0; r < 9; r++) {
      for (let c = 0; c < 9; c++) {
        if (givens[r][c] !== 0) continue;
        const val = st.userEntries[r][c];
        if (val !== 0 && val !== solution[r][c]) return true;
      }
    }
    return false;
  }

  function countPlacedDigit(n) {
    let count = 0;
    for (let r = 0; r < 9; r++) {
      for (let c = 0; c < 9; c++) {
        if (getVal(r, c) === n) count++;
      }
    }
    return count;
  }

  // -------------------------------------------------------------------------
  // Rendering
  // -------------------------------------------------------------------------

  function syncToolbarAndHeader() {
    const st = currentState();
    const { givens } = currentPuzzle();
    const selVal = st.userEntries[st.selected.r][st.selected.c];
    const selIsGiven = givens[st.selected.r][st.selected.c] !== 0;

    demoTierTabs.forEach((tab) => {
      tab.setAttribute('aria-pressed', String(tab.dataset.demoTier === activeDemoTier));
    });
    if (seedLabelEl) {
      seedLabelEl.textContent = GOLDEN_SEEDS[activeDemoTier].seed;
    }

    undoBtn.disabled = st.undoStack.length === 0 || st.paused;
    redoBtn.disabled = st.redoStack.length === 0 || st.paused;
    eraseBtn.disabled = st.paused || selIsGiven;
    hintBtn.disabled = st.paused || st.solved;
    checkBtn.disabled = st.paused;

    checkMenuItems.forEach((item) => {
      if (item.dataset.checkScope === 'cell') {
        item.disabled = selIsGiven || selVal === 0;
      }
    });

    if (completeBanner) completeBanner.hidden = !st.solved;
    if (completeText && st.solved) {
      completeText.textContent = `Puzzle complete · ${formatTime(st.elapsedSeconds)}`;
    }

    syncTimerUI();
  }

  function syncOptionsUI() {
    optionSwitches.forEach((input) => {
      const key = input.dataset.option;
      input.checked = Boolean(options[key]);
    });
  }

  function renderBoard() {
    const { givens } = currentPuzzle();
    const st = currentState();
    const errors = getFlaggedErrorCells();

    const selectedVal = getVal(st.selected.r, st.selected.c);
    const selBoxR = Math.floor(st.selected.r / 3);
    const selBoxC = Math.floor(st.selected.c / 3);

    gridEl.innerHTML = '';

    for (let boxR = 0; boxR < 3; boxR++) {
      for (let boxC = 0; boxC < 3; boxC++) {
        const boxEl = document.createElement('div');
        boxEl.className = 'sudoku-box';
        boxEl.setAttribute('role', 'presentation');

        for (let localR = 0; localR < 3; localR++) {
          for (let localC = 0; localC < 3; localC++) {
            const r = boxR * 3 + localR;
            const c = boxC * 3 + localC;
            const key = `${r},${c}`;
            const isGiven = givens[r][c] !== 0;
            const val = getVal(r, c);
            const isSelected = st.selected.r === r && st.selected.c === c;
            const isPeer =
              !isSelected &&
              ((options.highlightRow && r === st.selected.r) ||
                (options.highlightCol && c === st.selected.c) ||
                (options.highlightBox && boxR === selBoxR && boxC === selBoxC));
            const isIdentical =
              options.highlightIdentical && !isSelected && selectedVal !== 0 && val === selectedVal;
            const isError = errors.has(key);
            const isHint = st.hintCell && st.hintCell.r === r && st.hintCell.c === c;

            const btn = document.createElement('button');
            btn.type = 'button';
            btn.dataset.r = String(r);
            btn.dataset.c = String(c);
            btn.setAttribute('role', 'gridcell');
            btn.setAttribute('aria-selected', String(isSelected));
            btn.tabIndex = isSelected ? 0 : -1;

            const classes = ['sudoku-cell'];
            if (!isGiven && val !== 0) classes.push('is-normal');
            if (isError) classes.push('is-error');
            if (isHint && !isError) classes.push('is-hint');
            if (isSelected) classes.push('is-selected');
            else if (isIdentical && !isError && !isHint) classes.push('is-identical');
            else if (isPeer && !isError && !isHint) classes.push('is-peer');
            btn.className = classes.join(' ');

            const cands = val === 0 ? getDisplayedCandidates(r, c) : [];
            const labelParts = [`Row ${r + 1} Column ${c + 1}`];
            if (val !== 0) {
              labelParts.push(isGiven ? `Given ${val}` : `Normal ${val}`);
              if (isError) labelParts.push('mistake');
            } else if (cands.length > 0) {
              labelParts.push(`Candidates ${cands.join(', ')}`);
            } else {
              labelParts.push('empty');
            }
            if (isHint) labelParts.push('hint');
            btn.setAttribute('aria-label', labelParts.join(', '));

            if (isError) {
              const dot = document.createElement('span');
              dot.className = 'cell-error-dot';
              dot.setAttribute('aria-hidden', 'true');
              btn.appendChild(dot);
            }

            if (val !== 0) {
              const span = document.createElement('span');
              span.className = 'cell-digit';
              span.textContent = String(val);
              btn.appendChild(span);
            } else if (cands.length > 0) {
              const cg = document.createElement('div');
              cg.className = 'cell-candidates';
              const set = new Set(cands);
              for (let n = 1; n <= 9; n++) {
                const cs = document.createElement('span');
                cs.className = 'cell-cand';
                cs.textContent = set.has(n) ? String(n) : '';
                cg.appendChild(cs);
              }
              btn.appendChild(cg);
            }

            btn.addEventListener('click', () => {
              st.selected = { r, c };
              renderAll();
              saveState();
              focusSelectedCell();
            });

            boxEl.appendChild(btn);
          }
        }
        gridEl.appendChild(boxEl);
      }
    }
  }

  function renderKeypad() {
    keypadEl.classList.toggle('is-candidate', demoMode === 'candidate');
    keypadEl.innerHTML = '';
    for (let n = 1; n <= 9; n++) {
      const remaining = Math.max(0, 9 - countPlacedDigit(n));
      const btn = document.createElement('button');
      btn.type = 'button';
      btn.className = 'key-btn';
      if (demoMode === 'normal' && options.showRemainingCount && remaining === 0) {
        btn.classList.add('is-depleted');
      }

      const digitSpan = document.createElement('span');
      digitSpan.className = 'key-digit';
      digitSpan.textContent = String(n);
      btn.appendChild(digitSpan);

      if (demoMode === 'normal' && options.showRemainingCount) {
        const countSpan = document.createElement('span');
        countSpan.className = 'key-count';
        countSpan.textContent = String(remaining);
        btn.appendChild(countSpan);
      }

      const aria =
        demoMode === 'candidate'
          ? `Toggle Candidate ${n}`
          : options.showRemainingCount
            ? `Enter Normal ${n}, ${remaining} remaining`
            : `Enter Normal ${n}`;
      btn.setAttribute('aria-label', aria);

      btn.addEventListener('click', () => applyDigit(n));
      keypadEl.appendChild(btn);
    }
  }

  function renderAll() {
    syncOptionsUI();
    syncToolbarAndHeader();
    renderBoard();
    renderKeypad();
  }

  function focusSelectedCell() {
    const st = currentState();
    const el = gridEl.querySelector(`[data-r="${st.selected.r}"][data-c="${st.selected.c}"]`);
    if (el) el.focus({ preventScroll: true });
  }

  // -------------------------------------------------------------------------
  // Mutations (all undoable)
  // -------------------------------------------------------------------------

  function removeManualError(st, key) {
    const idx = st.manualErrorCells.indexOf(key);
    if (idx !== -1) st.manualErrorCells.splice(idx, 1);
  }

  function applyDigit(n) {
    const st = currentState();
    if (st.paused) return;
    const { givens } = currentPuzzle();
    const { r, c } = st.selected;
    if (givens[r][c] !== 0) {
      announce('Given cell cannot be changed.');
      return;
    }
    const key = `${r},${c}`;
    const wasSolved = st.solved;

    if (demoMode === 'normal') {
      pushHistory(st);
      const next = st.userEntries[r][c] === n ? 0 : n;
      st.userEntries[r][c] = next;
      if (next !== 0) {
        delete st.candidates[key];
      }
      removeManualError(st, key);
      if (st.hintCell && st.hintCell.r === r && st.hintCell.c === c) {
        st.hintCell = null;
      }
      st.solved = isPuzzleSolved(activeDemoTier, st.userEntries);
      announce(next === 0 ? `Cleared row ${r + 1} column ${c + 1}.` : `Entered Normal ${next}.`);
      if (!wasSolved && st.solved) {
        playCompletionChime();
        showToast('Puzzle complete!', 'success');
      }
    } else {
      if (st.userEntries[r][c] !== 0) return;
      pushHistory(st);
      if (options.autoCandidates) {
        const legal = computeLegalCandidates(r, c);
        if (!legal.includes(n)) {
          // Restore history since no legal auto candidate changed
          st.undoStack.pop();
          return;
        }
        const ex = new Set(st.autoCandidateExcluded[key] || []);
        if (ex.has(n)) {
          ex.delete(n);
          announce(`Candidate ${n} restored.`);
        } else {
          ex.add(n);
          announce(`Candidate ${n} hidden.`);
        }
        const arr = Array.from(ex).sort((a, b) => a - b);
        if (arr.length > 0) st.autoCandidateExcluded[key] = arr;
        else delete st.autoCandidateExcluded[key];
      } else {
        const set = new Set(st.candidates[key] || []);
        if (set.has(n)) {
          set.delete(n);
          announce(`Candidate ${n} removed.`);
        } else {
          set.add(n);
          announce(`Candidate ${n} added.`);
        }
        const arr = Array.from(set).sort((a, b) => a - b);
        if (arr.length > 0) st.candidates[key] = arr;
        else delete st.candidates[key];
      }
    }

    renderAll();
    saveState();
  }

  function eraseSelected() {
    const st = currentState();
    if (st.paused) return;
    const { givens } = currentPuzzle();
    const { r, c } = st.selected;
    if (givens[r][c] !== 0) return;
    const key = `${r},${c}`;
    const hasContent =
      st.userEntries[r][c] !== 0 ||
      (st.candidates[key] && st.candidates[key].length > 0) ||
      (st.autoCandidateExcluded[key] && st.autoCandidateExcluded[key].length > 0) ||
      st.manualErrorCells.includes(key);
    if (!hasContent) return;

    pushHistory(st);
    st.userEntries[r][c] = 0;
    delete st.candidates[key];
    delete st.autoCandidateExcluded[key];
    removeManualError(st, key);
    st.solved = false;
    announce(`Cleared row ${r + 1} column ${c + 1}.`);
    renderAll();
    saveState();
  }

  function triggerHint() {
    const st = currentState();
    if (st.paused || st.solved) return;

    if (hasAnyMistake()) {
      showToast('Fix an incorrect entry first, or use Check to find it.', 'warning');
      return;
    }

    let target = null;
    let bestCount = 10;
    for (let r = 0; r < 9; r++) {
      for (let c = 0; c < 9; c++) {
        if (getVal(r, c) !== 0) continue;
        const lc = computeLegalCandidates(r, c);
        if (lc.length > 0 && lc.length < bestCount) {
          bestCount = lc.length;
          target = { r, c };
        }
      }
    }
    if (!target) {
      showToast('No empty cells left to hint.', 'success');
      return;
    }

    st.hintCell = { r: target.r, c: target.c };
    st.selected = { r: target.r, c: target.c };
    renderAll();
    saveState();
    announce(`Hint highlighted at row ${target.r + 1} column ${target.c + 1}.`);
    focusSelectedCell();
  }

  function runManualCheck(scope) {
    const st = currentState();
    if (st.paused) return;
    const { givens, solution } = currentPuzzle();
    const { r: sr, c: sc } = st.selected;
    const coords = [];

    if (scope === 'cell') {
      coords.push([sr, sc]);
    } else if (scope === 'row') {
      for (let c = 0; c < 9; c++) coords.push([sr, c]);
    } else if (scope === 'col') {
      for (let r = 0; r < 9; r++) coords.push([r, sc]);
    } else if (scope === 'box') {
      const br = Math.floor(sr / 3) * 3;
      const bc = Math.floor(sc / 3) * 3;
      for (let dr = 0; dr < 3; dr++) {
        for (let dc = 0; dc < 3; dc++) {
          coords.push([br + dr, bc + dc]);
        }
      }
    }

    const newlyFlagged = [];
    let mistakesInScope = 0;
    for (const [r, c] of coords) {
      if (givens[r][c] !== 0) continue;
      const val = st.userEntries[r][c];
      if (val !== 0 && val !== solution[r][c]) {
        mistakesInScope++;
        const k = `${r},${c}`;
        if (!st.manualErrorCells.includes(k)) newlyFlagged.push(k);
      }
    }

    if (newlyFlagged.length > 0) {
      pushHistory(st);
      st.manualErrorCells.push(...newlyFlagged);
    }

    closePopovers();
    renderAll();
    saveState();

    const scopeNames = {
      cell: 'this cell',
      row: 'this row',
      col: 'this column',
      box: 'this box',
    };
    if (mistakesInScope === 0) {
      showToast(`No mistakes in ${scopeNames[scope]}.`, 'success');
    } else {
      showToast(
        mistakesInScope === 1
          ? `1 mistake found in ${scopeNames[scope]}.`
          : `${mistakesInScope} mistakes found in ${scopeNames[scope]}.`,
        'error'
      );
    }
  }

  function resetCurrentPuzzle() {
    puzzleStates[activeDemoTier] = createInitialPuzzleState(activeDemoTier);
    closePopovers();
    setMode('normal');
    renderAll();
    saveState();
    showToast('Puzzle reset.', '');
  }

  function setMode(mode) {
    demoMode = mode;
    normalBtn.setAttribute('aria-pressed', String(mode === 'normal'));
    candBtn.setAttribute('aria-pressed', String(mode === 'candidate'));
    renderKeypad();
  }

  function switchDemoTier(tierKey) {
    if (!PARSED_PUZZLES[tierKey]) return;
    if (activeDemoTier !== tierKey) {
      activeDemoTier = tierKey;
      closePopovers();
      renderAll();
      saveState();
      announce(`Loaded ${GOLDEN_SEEDS[tierKey].label} Seed ${GOLDEN_SEEDS[tierKey].seed}.`);
    }
  }

  // -------------------------------------------------------------------------
  // Popovers (Options & Manual Check)
  // -------------------------------------------------------------------------

  function closePopovers() {
    if (optionsPopover) optionsPopover.hidden = true;
    if (optionsBtn) optionsBtn.setAttribute('aria-expanded', 'false');
    if (checkPopover) checkPopover.hidden = true;
    if (checkBtn) checkBtn.setAttribute('aria-expanded', 'false');
  }

  function togglePopover(popover, triggerBtn) {
    const willOpen = popover.hidden;
    closePopovers();
    if (willOpen) {
      popover.hidden = false;
      triggerBtn.setAttribute('aria-expanded', 'true');
    }
  }

  optionsBtn.addEventListener('click', (e) => {
    e.stopPropagation();
    togglePopover(optionsPopover, optionsBtn);
  });

  checkBtn.addEventListener('click', (e) => {
    e.stopPropagation();
    syncToolbarAndHeader();
    togglePopover(checkPopover, checkBtn);
  });

  optionsPopover.addEventListener('click', (e) => e.stopPropagation());
  checkPopover.addEventListener('click', (e) => e.stopPropagation());

  document.addEventListener('click', () => {
    closePopovers();
  });

  optionSwitches.forEach((input) => {
    input.addEventListener('change', () => {
      const key = input.dataset.option;
      options[key] = input.checked;
      saveOptions();
      renderAll();
    });
  });

  checkMenuItems.forEach((item) => {
    item.addEventListener('click', () => {
      runManualCheck(item.dataset.checkScope);
    });
  });

  demoTierTabs.forEach((tab) => {
    tab.addEventListener('click', () => switchDemoTier(tab.dataset.demoTier));
  });

  normalBtn.addEventListener('click', () => setMode('normal'));
  candBtn.addEventListener('click', () => setMode('candidate'));
  hintBtn.addEventListener('click', triggerHint);
  eraseBtn.addEventListener('click', eraseSelected);
  resetBtn.addEventListener('click', resetCurrentPuzzle);

  // Keyboard shortcuts
  gridEl.addEventListener('keydown', (e) => {
    const st = currentState();
    if (st.paused) return;
    let handled = true;
    if ((e.metaKey || e.ctrlKey) && e.key.toLowerCase() === 'z') {
      if (e.shiftKey) redo();
      else undo();
    } else if ((e.metaKey || e.ctrlKey) && e.key.toLowerCase() === 'y') {
      redo();
    } else if (e.key === 'ArrowUp') {
      st.selected = { r: (st.selected.r + 8) % 9, c: st.selected.c };
      renderAll();
      saveState();
      focusSelectedCell();
    } else if (e.key === 'ArrowDown') {
      st.selected = { r: (st.selected.r + 1) % 9, c: st.selected.c };
      renderAll();
      saveState();
      focusSelectedCell();
    } else if (e.key === 'ArrowLeft') {
      st.selected = { r: st.selected.r, c: (st.selected.c + 8) % 9 };
      renderAll();
      saveState();
      focusSelectedCell();
    } else if (e.key === 'ArrowRight') {
      st.selected = { r: st.selected.r, c: (st.selected.c + 1) % 9 };
      renderAll();
      saveState();
      focusSelectedCell();
    } else if (e.key >= '1' && e.key <= '9') {
      applyDigit(Number(e.key));
      focusSelectedCell();
    } else if (e.key === 'Backspace' || e.key === 'Delete' || e.key === '0') {
      eraseSelected();
      focusSelectedCell();
    } else if (e.key === 'n' || e.key === 'N') {
      setMode('normal');
    } else if (e.key === 'c' || e.key === 'C') {
      setMode('candidate');
    } else if (e.key === 'h' || e.key === 'H') {
      triggerHint();
    } else {
      handled = false;
    }
    if (handled) e.preventDefault();
  });

  // Global Undo/Redo when focus is inside the demo device frame
  document.addEventListener('keydown', (e) => {
    if (e.key === 'Escape') {
      closePopovers();
      closeLightbox();
      return;
    }
    const tag = e.target && e.target.tagName;
    if (tag === 'INPUT' || tag === 'TEXTAREA') return;
    if ((e.metaKey || e.ctrlKey) && e.key.toLowerCase() === 'z' && !gridEl.contains(e.target)) {
      if (e.shiftKey) redo();
      else undo();
      e.preventDefault();
    } else if ((e.metaKey || e.ctrlKey) && e.key.toLowerCase() === 'y' && !gridEl.contains(e.target)) {
      redo();
      e.preventDefault();
    }
  });

  // -------------------------------------------------------------------------
  // Seed Share Card (real golden v1 seeds + Load in demo)
  // -------------------------------------------------------------------------

  const seedTabs = document.querySelectorAll('[data-seed-tier]');
  const seedCodeEl = document.getElementById('showcase-seed-code');
  const seedMessageEl = document.getElementById('showcase-seed-message');
  const seedMetaEl = document.getElementById('showcase-seed-meta');
  const copySeedBtn = document.getElementById('showcase-copy-code');
  const copyMsgBtn = document.getElementById('showcase-copy-message');
  const loadDemoBtn = document.getElementById('showcase-load-demo');

  function updateSeedCard(tierKey) {
    activeSeedCardKey = tierKey;
    const entry = GOLDEN_SEEDS[tierKey] || GOLDEN_SEEDS.hard;
    seedTabs.forEach((tab) => {
      tab.setAttribute('aria-pressed', String(tab.dataset.seedTier === tierKey));
    });
    if (seedCodeEl) seedCodeEl.textContent = entry.seed;
    if (seedMetaEl) seedMetaEl.textContent = entry.meta;
    if (seedMessageEl) {
      seedMessageEl.textContent = `Gridline ${entry.label} · Seed ${entry.seed}`;
    }
  }

  seedTabs.forEach((tab) => {
    tab.addEventListener('click', () => updateSeedCard(tab.dataset.seedTier));
  });

  if (loadDemoBtn) {
    loadDemoBtn.addEventListener('click', () => {
      switchDemoTier(activeSeedCardKey);
      if (demoFrame) {
        demoFrame.scrollIntoView({ behavior: 'smooth', block: 'center' });
      }
      showToast(`Loaded ${GOLDEN_SEEDS[activeSeedCardKey].label} · ${GOLDEN_SEEDS[activeSeedCardKey].seed}`, '');
    });
  }

  async function copyText(text) {
    if (navigator.clipboard && window.isSecureContext) {
      try {
        await navigator.clipboard.writeText(text);
        return true;
      } catch (_) {
        // fall through to textarea fallback
      }
    }
    try {
      const ta = document.createElement('textarea');
      ta.value = text;
      ta.setAttribute('readonly', '');
      ta.style.position = 'fixed';
      ta.style.opacity = '0';
      document.body.appendChild(ta);
      ta.select();
      const ok = document.execCommand('copy');
      document.body.removeChild(ta);
      return ok;
    } catch (_) {
      return false;
    }
  }

  function bindCopyButton(btn, getText) {
    if (!btn) return;
    const textSpan = btn.querySelector('.copy-label');
    let timer = null;
    btn.addEventListener('click', async () => {
      await copyText(getText());
      btn.classList.add('is-copied');
      if (textSpan) textSpan.textContent = 'Copied';
      if (timer) clearTimeout(timer);
      timer = setTimeout(() => {
        btn.classList.remove('is-copied');
        if (textSpan) textSpan.textContent = 'Copy';
      }, 1500);
    });
  }

  bindCopyButton(copySeedBtn, () => (GOLDEN_SEEDS[activeSeedCardKey] || GOLDEN_SEEDS.hard).seed);
  bindCopyButton(copyMsgBtn, () => {
    const entry = GOLDEN_SEEDS[activeSeedCardKey] || GOLDEN_SEEDS.hard;
    return `Gridline ${entry.label} · Seed ${entry.seed}`;
  });

  updateSeedCard('hard');

  // -------------------------------------------------------------------------
  // Screenshot Lightbox
  // -------------------------------------------------------------------------

  const lightbox = document.getElementById('lightbox');
  const lightboxImg = document.getElementById('lightbox-img');
  const lightboxCaption = document.getElementById('lightbox-caption');
  const lightboxClose = document.getElementById('lightbox-close');
  let lastTrigger = null;

  function openLightbox(src, alt, caption, trigger) {
    if (!lightbox || !lightboxImg) return;
    lastTrigger = trigger || null;
    lightboxImg.src = src;
    lightboxImg.alt = alt;
    if (lightboxCaption) lightboxCaption.textContent = caption;
    lightbox.hidden = false;
    document.body.style.overflow = 'hidden';
    if (lightboxClose) lightboxClose.focus();
  }

  function closeLightbox() {
    if (!lightbox || lightbox.hidden) return;
    lightbox.hidden = true;
    document.body.style.overflow = '';
    if (lastTrigger) lastTrigger.focus();
  }

  document.querySelectorAll('[data-lightbox-src]').forEach((btn) => {
    btn.addEventListener('click', () => {
      openLightbox(
        btn.dataset.lightboxSrc,
        btn.dataset.lightboxAlt || '',
        btn.dataset.lightboxCaption || '',
        btn
      );
    });
  });

  if (lightboxClose) lightboxClose.addEventListener('click', closeLightbox);
  if (lightbox) {
    lightbox.addEventListener('click', (e) => {
      if (e.target === lightbox) closeLightbox();
    });
  }

  // -------------------------------------------------------------------------
  // Live Release Metadata (graceful static fallback to v0.2.1 / 1.6 MB)
  // -------------------------------------------------------------------------

  async function hydrateLatestRelease() {
    try {
      const controller = new AbortController();
      const timeout = setTimeout(() => controller.abort(), 3500);
      const res = await fetch(RELEASES_API, {
        headers: { Accept: 'application/vnd.github+json' },
        signal: controller.signal,
      });
      clearTimeout(timeout);
      if (!res.ok) return;
      const data = await res.json();
      const tag = typeof data.tag_name === 'string' && data.tag_name.trim()
        ? data.tag_name.trim()
        : FALLBACK_VERSION;

      const pill = document.getElementById('version-pill');
      const footerLabel = document.getElementById('footer-download-label');
      if (pill) pill.textContent = tag;
      if (footerLabel) footerLabel.textContent = `Download Gridline ${tag}`;

      if (Array.isArray(data.assets)) {
        const apk = data.assets.find((a) => typeof a.name === 'string' && a.name.endsWith('.apk'));
        if (apk && typeof apk.size === 'number' && apk.size > 0) {
          const mb = (apk.size / (1024 * 1024)).toFixed(1);
          const sizeEl = document.getElementById('apk-size-value');
          if (sizeEl) sizeEl.textContent = `${mb} MB`;
        }
      }
    } catch (_) {
      // Static fallback stays untouched when offline or rate-limited
    }
  }

  // Initial render
  setMode('normal');
  renderAll();
  startTimerLoop();
  hydrateLatestRelease();
})();
