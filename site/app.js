(function () {
  'use strict';

  const THEME_STORAGE_KEY = 'gridline-theme';
  const FALLBACK_VERSION = 'v0.2.1';
  const RELEASES_API = 'https://api.github.com/repos/manojvignesh/Gridline/releases/latest';

  // Frozen v1 golden puzzle H-7K2M9Q (verified by PuzzleGeneratorTest.kt)
  const GOLDEN_GIVENS =
    '010800005700000403000003020000018090090206010080950000060300000209000008500001040';
  const GOLDEN_SOLUTION =
    '913824675752169483846573921327418596495236817681957234164382759239745168578691342';

  // Frozen v1 golden seeds for the deterministic sharing card
  const GOLDEN_SEEDS = {
    easy: {
      label: 'Easy',
      seed: 'E-4M9K2P',
      meta: '36 Givens · Singles',
    },
    medium: {
      label: 'Medium',
      seed: 'M-8Q3X7T',
      meta: '30 Givens · Hidden Pair',
    },
    hard: {
      label: 'Hard',
      seed: 'H-7K2M9Q',
      meta: '26 Givens · Hidden Triple',
    },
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

  const givens = parseGrid(GOLDEN_GIVENS);
  const solution = parseGrid(GOLDEN_SOLUTION);

  // Curated opening state on H-7K2M9Q: valid Normal entries + 1 natural conflict
  function createInitialEntries() {
    const board = Array.from({ length: 9 }, () => Array(9).fill(0));
    const seededNormals = [
      [0, 2, 3], [0, 4, 2],
      [1, 2, 2],
      [2, 0, 8], [2, 2, 6],
      [4, 0, 4], [4, 4, 3],
      [4, 6, 9], // intentional duplicate with given 9 at [4,1] to showcase conflict dot
      [5, 0, 6], [5, 2, 1],
      [6, 2, 4], [6, 6, 7],
      [7, 1, 3], [7, 6, 1],
      [8, 2, 8],
    ];
    for (const [r, c, v] of seededNormals) {
      if (givens[r][c] === 0) board[r][c] = v;
    }
    return board;
  }

  function createInitialCandidates() {
    return {
      '0,6': [6, 7, 9],
      '0,7': [6, 7],
      '3,3': [4, 7],
      '3,6': [5, 6],
      '4,8': [7],
    };
  }

  let userEntries = createInitialEntries();
  let candidates = createInitialCandidates();
  let demoMode = 'normal';
  let selected = { r: 3, c: 6 };
  let hintCell = { r: 3, c: 3 };
  let activeSeedKey = 'hard';
  let solved = false;

  const gridEl = document.getElementById('demo-sudoku-grid');
  const keypadEl = document.getElementById('demo-keypad');
  const normalBtn = document.getElementById('demo-mode-normal');
  const candBtn = document.getElementById('demo-mode-candidate');
  const hintBtn = document.getElementById('demo-hint-btn');
  const eraseBtn = document.getElementById('demo-erase-btn');
  const resetBtn = document.getElementById('demo-reset-btn');
  const completeBanner = document.getElementById('demo-complete');
  const liveStatus = document.getElementById('demo-live-status');
  const themeToggleBtn = document.getElementById('theme-toggle-btn');
  const themeToggleLabel = document.getElementById('theme-toggle-label');
  const themeIconMoon = document.getElementById('theme-icon-moon');
  const themeIconSun = document.getElementById('theme-icon-sun');
  const themeColorMeta = document.querySelector('meta[name="theme-color"]');

  function announce(msg) {
    if (liveStatus) liveStatus.textContent = msg;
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
      // Ignore storage errors in private browsing
    }
    syncThemeUI();
  }

  themeToggleBtn.addEventListener('click', () => {
    setTheme(!isDarkActive());
  });
  syncThemeUI();

  // -------------------------------------------------------------------------
  // Sudoku Logic & Rendering
  // -------------------------------------------------------------------------

  function getVal(r, c) {
    return givens[r][c] || userEntries[r][c] || 0;
  }

  function getConflicts() {
    const conflicts = new Set();
    for (let r = 0; r < 9; r++) {
      for (let c = 0; c < 9; c++) {
        if (givens[r][c] !== 0) continue;
        const val = userEntries[r][c];
        if (val === 0) continue;

        let dup = false;
        for (let i = 0; i < 9; i++) {
          if (i !== c && getVal(r, i) === val) { dup = true; break; }
          if (i !== r && getVal(i, c) === val) { dup = true; break; }
        }
        if (!dup) {
          const br = Math.floor(r / 3) * 3;
          const bc = Math.floor(c / 3) * 3;
          for (let dr = 0; dr < 3 && !dup; dr++) {
            for (let dc = 0; dc < 3; dc++) {
              const rr = br + dr;
              const cc = bc + dc;
              if ((rr !== r || cc !== c) && getVal(rr, cc) === val) {
                dup = true;
                break;
              }
            }
          }
        }
        if (dup) conflicts.add(`${r},${c}`);
      }
    }
    return conflicts;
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

  function checkSolved() {
    for (let r = 0; r < 9; r++) {
      for (let c = 0; c < 9; c++) {
        if (getVal(r, c) !== solution[r][c]) return false;
      }
    }
    return true;
  }

  function renderBoard() {
    const conflicts = getConflicts();
    solved = checkSolved();
    if (completeBanner) completeBanner.hidden = !solved;

    const selectedVal = getVal(selected.r, selected.c);
    const selBoxR = Math.floor(selected.r / 3);
    const selBoxC = Math.floor(selected.c / 3);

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
            const isSelected = selected.r === r && selected.c === c;
            const isPeer =
              !isSelected &&
              (r === selected.r || c === selected.c || (boxR === selBoxR && boxC === selBoxC));
            const isIdentical = !isSelected && selectedVal !== 0 && val === selectedVal;
            const isError = conflicts.has(key);
            const isHint = hintCell && hintCell.r === r && hintCell.c === c;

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

            const labelParts = [`Row ${r + 1} Column ${c + 1}`];
            if (val !== 0) {
              labelParts.push(isGiven ? `Given ${val}` : `Normal ${val}`);
              if (isError) labelParts.push('conflict');
            } else if (candidates[key] && candidates[key].length > 0) {
              labelParts.push(`Candidates ${candidates[key].join(', ')}`);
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
            } else if (candidates[key] && candidates[key].length > 0) {
              const cg = document.createElement('div');
              cg.className = 'cell-candidates';
              const set = new Set(candidates[key]);
              for (let n = 1; n <= 9; n++) {
                const cs = document.createElement('span');
                cs.className = 'cell-cand';
                cs.textContent = set.has(n) ? String(n) : '';
                cg.appendChild(cs);
              }
              btn.appendChild(cg);
            }

            btn.addEventListener('click', () => {
              selected = { r, c };
              renderBoard();
              focusSelectedCell();
            });

            boxEl.appendChild(btn);
          }
        }
        gridEl.appendChild(boxEl);
      }
    }
  }

  function focusSelectedCell() {
    const el = gridEl.querySelector(`[data-r="${selected.r}"][data-c="${selected.c}"]`);
    if (el) el.focus({ preventScroll: true });
  }

  function renderKeypad() {
    keypadEl.classList.toggle('is-candidate', demoMode === 'candidate');
    keypadEl.innerHTML = '';
    for (let n = 1; n <= 9; n++) {
      const btn = document.createElement('button');
      btn.type = 'button';
      btn.className = 'key-btn';
      btn.textContent = String(n);
      btn.setAttribute(
        'aria-label',
        demoMode === 'candidate' ? `Toggle Candidate ${n}` : `Enter Normal ${n}`
      );
      btn.addEventListener('click', () => applyDigit(n));
      keypadEl.appendChild(btn);
    }
  }

  function applyDigit(n) {
    const { r, c } = selected;
    if (givens[r][c] !== 0) {
      announce('Given cell cannot be changed.');
      return;
    }
    const key = `${r},${c}`;
    if (demoMode === 'normal') {
      const next = userEntries[r][c] === n ? 0 : n;
      userEntries[r][c] = next;
      if (next !== 0) delete candidates[key];
      if (hintCell && hintCell.r === r && hintCell.c === c) hintCell = null;
      announce(next === 0 ? `Cleared row ${r + 1} column ${c + 1}.` : `Entered ${next}.`);
    } else {
      if (userEntries[r][c] !== 0) return;
      const set = new Set(candidates[key] || []);
      if (set.has(n)) set.delete(n);
      else set.add(n);
      candidates[key] = Array.from(set).sort((a, b) => a - b);
      announce(`Candidate ${n} ${set.has(n) ? 'added' : 'removed'}.`);
    }
    renderBoard();
  }

  function eraseSelected() {
    const { r, c } = selected;
    if (givens[r][c] !== 0) return;
    const key = `${r},${c}`;
    userEntries[r][c] = 0;
    delete candidates[key];
    announce(`Cleared row ${r + 1} column ${c + 1}.`);
    renderBoard();
  }

  function triggerHint() {
    let target = null;
    // Prefer an empty cell with the fewest legal candidates
    let bestCount = 10;
    for (let r = 0; r < 9; r++) {
      for (let c = 0; c < 9; c++) {
        if (getVal(r, c) !== 0) continue;
        const lc = computeLegalCandidates(r, c);
        if (lc.length > 0 && lc.length < bestCount) {
          bestCount = lc.length;
          target = { r, c, lc };
        }
      }
    }
    if (!target) {
      announce('No empty cells left to hint.');
      return;
    }
    hintCell = { r: target.r, c: target.c };
    selected = { r: target.r, c: target.c };
    const key = `${target.r},${target.c}`;
    if (!candidates[key] || candidates[key].length === 0) {
      candidates[key] = target.lc;
    }
    renderBoard();
    announce(`Hint at row ${target.r + 1} column ${target.c + 1}.`);
  }

  function setMode(mode) {
    demoMode = mode;
    normalBtn.setAttribute('aria-pressed', String(mode === 'normal'));
    candBtn.setAttribute('aria-pressed', String(mode === 'candidate'));
    renderKeypad();
  }

  normalBtn.addEventListener('click', () => setMode('normal'));
  candBtn.addEventListener('click', () => setMode('candidate'));
  hintBtn.addEventListener('click', triggerHint);
  eraseBtn.addEventListener('click', eraseSelected);

  resetBtn.addEventListener('click', () => {
    userEntries = createInitialEntries();
    candidates = createInitialCandidates();
    hintCell = { r: 3, c: 3 };
    selected = { r: 3, c: 6 };
    setMode('normal');
    renderBoard();
    announce('Demo board reset.');
  });

  gridEl.addEventListener('keydown', (e) => {
    let handled = true;
    if (e.key === 'ArrowUp') {
      selected = { r: (selected.r + 8) % 9, c: selected.c };
      renderBoard();
      focusSelectedCell();
    } else if (e.key === 'ArrowDown') {
      selected = { r: (selected.r + 1) % 9, c: selected.c };
      renderBoard();
      focusSelectedCell();
    } else if (e.key === 'ArrowLeft') {
      selected = { r: selected.r, c: (selected.c + 8) % 9 };
      renderBoard();
      focusSelectedCell();
    } else if (e.key === 'ArrowRight') {
      selected = { r: selected.r, c: (selected.c + 1) % 9 };
      renderBoard();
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
      focusSelectedCell();
    } else {
      handled = false;
    }
    if (handled) e.preventDefault();
  });

  // -------------------------------------------------------------------------
  // Seed Share Card (real golden v1 seeds, zero fake URLs)
  // -------------------------------------------------------------------------

  const seedTabs = document.querySelectorAll('[data-seed-tier]');
  const seedCodeEl = document.getElementById('showcase-seed-code');
  const seedMessageEl = document.getElementById('showcase-seed-message');
  const seedMetaEl = document.getElementById('showcase-seed-meta');
  const copySeedBtn = document.getElementById('showcase-copy-code');
  const copyMsgBtn = document.getElementById('showcase-copy-message');

  function updateSeedCard(tierKey) {
    activeSeedKey = tierKey;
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

  bindCopyButton(copySeedBtn, () => (GOLDEN_SEEDS[activeSeedKey] || GOLDEN_SEEDS.hard).seed);
  bindCopyButton(copyMsgBtn, () => {
    const entry = GOLDEN_SEEDS[activeSeedKey] || GOLDEN_SEEDS.hard;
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
  document.addEventListener('keydown', (e) => {
    if (e.key === 'Escape') closeLightbox();
  });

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
  renderBoard();
  hydrateLatestRelease();
})();
