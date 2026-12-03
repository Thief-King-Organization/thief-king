# Responsive layout

Make the frontend layout (especially button placement) adapt to laptop, desktop and large screens.
Branch: `style/responsive-layout` (stacked on `test/frontend-suite`). Plain CSS in `frontend/src/styles/`.

## Specs

- S1. Game table scales with the viewport: the table, hand, own seat, rivals and play area fit fully
  inside the window at 1024×600, 1366×768, 1920×1080 and 2560×1440 (no fixed 1000×620 stage that clips;
  scale with `min()` of available width/height or an equivalent), and grows on large screens.
- S2. Floating game controls never overlap each other or the hand: top-right stack (`.game-top-actions`,
  `.winning-card-drawer`, `.winning-card-panel`), `.round-info` vs `.turn-banner`, `.play-card-confirm`
  vs the hand, chat panel/launcher, sound panel, leave button. The invisible `::before` hover area of
  `.game-sound-control` must not block clicks on neighbouring controls.
- S3. Short screens: no page clips its bottom buttons. Replace `height: 100vh` + `overflow: hidden`
  page containers with `min-height: 100dvh` (100vh fallback) and allow scrolling; add height-based
  media queries (e.g. `max-height: 720px`) that compact spacing. Modals get `max-height` + internal scroll.
- S4. One shared button sizing system: buttons use the `--tk-btn-*` / `--tk-icon-btn` / `--tk-edge`
  variables from `styles/index.css`; consistent height, radius and padding across pages; primary
  touch targets ≥ 44px; labels may wrap instead of being clipped.
- S5. Large screens (≥1600px) scale up via root font-size and wider content caps; layout stays centred
  and proportionate at 2560×1440.
- S6. Electron window cannot shrink below the smallest supported size (1024×600). Unused
  `styles/App.css` (Vite template leftover, imported nowhere) is removed.
- S7. No behavior change: existing class names used by tests are kept; `pnpm test`, `pnpm lint`,
  `pnpm typecheck` and `pnpm build` keep passing.

## Tasks

- T1 [S4,S5,S6] Shared tokens + root scaling in `styles/index.css`, Electron min size, remove `App.css` — inline — commit: 5f8fb98
- T2 [S1,S2,S3,S4,S5,S7] Game screens: `game.css`, `game-chat.css`, `sound-settings.css`, `game-ranking.css`, `lobby.css` (+ `pages/game/**` TSX only if a wrapper is required) — worker — commit: 3c916f4
- T3 [S3,S4,S5,S7] Other pages: `auth.css`, `home.css`, `games.css`, `history.css`, `profile.css`, `player-stats.css`, `modal.css` — worker — commit: e683c88
- T4 [S1-S7] Full checks, screenshots at the four sizes, independent verify — inline — partial: checks + native review done, game/protected screens need a manual visual pass — commit: fd6ecfe
- T5 [S1,S2,S3,S4,S7] Review follow-ups from L8: named stage/offset variables, drop the no-op `perspective`, lobby vh fallback, remove magic offsets — inline — commit: 3e17362

## Log

- L1 (user, verbatim): "me gustaria que se hiciera una revision de apartado estetico de la aplicacion, sobre todo me refiero a la disposicion de los botones que ahora mismo no se adapta bien a los distintos tamaños de las pantallas"
- L2 Review (read-only, explorer + login screenshots): fixed 1000×620 game stage with `100vh`/`overflow:hidden` and no `@media` in `game.css`; overlapping fixed/absolute corner controls; `100vh`+`overflow:hidden` on home/lobby/history/stats; only phone-width breakpoints (600/768/900), no `max-height` or large-screen queries; ~13 independent button classes (heights 42/44/46); Electron window has no min size; `App.css` unused. Login card clipped at 1024×600.
- L3 Proposed plan: (1) scale the game table to the viewport and order corners, (2) `min-height:100dvh` + scroll and `max-height` breakpoints, (3) shared button system with size variables, (4) Electron min size + large-screen breakpoints.
- L4 (user, verbatim): "venga dale con todo"
- L5 Engram unavailable in this session: no memory mirror.
- L6 Session cut mid-T2/T3. Resume (2026-12-02, user: "la anterior conversacion se corto de repente, intenta continuar por donde lo dejamos por favor"): T3 diff complete, lint/typecheck/test/build green, committed e683c88. T2 left only `game.css` partially edited (uncommitted); relaunched to finish it plus the remaining four files.
- L7 T4 evidence: after 3c916f4, `pnpm lint` 0 (3 pre-existing warnings), `pnpm typecheck` 0, `pnpm test --run` 0 (51 files / 577 tests), `pnpm build` 0. Headless Chromium screenshots at 1024x600, 1366x768, 1920x1080, 2560x1440: login/register fit fully (login card no longer clipped at 1024x600). Protected pages (home, games, profile, history, stats, lobby, game, ranking) redirect to login without a backend session, so S1/S2/S5 on those screens are NOT visually verified yet. Assess: no Task Size high-risk item, no independent verifier required (native tier high only from the `auth.css` filename). Native review 5f8fb98..3c916f4 (readability + reliability) approved, lineage review-380ca030e9060d4f.
- L8 Follow-ups (non-blocking review findings): R2-001/R3-003 stage size 1080x800, overlay 84px offset and stepped --table-sx/sy hard-coded, derive from shared variables; R2-002 play overlay padding assumes a centred stage; R2-003 `+ 4rem` banner offset in sound-settings.css; R2-004 unexplained 160px on leave button; R2-005 lobby list 22rem/18rem offsets, missing vh fallback; R2-006 extra 12px in --history-top-space; R2-007 redundant min-height/height in player-stats.css 900px block; R3-002 overflow:auto + perspective lets fixed controls scroll when the stage overflows (below the Electron minimum or at the 0.4 clamp); R3-004 the lobby `.capacity-wrapper` rule now applies (it was dropped before), include it in the visual check.
- L9 (user, 2026-12-03, verbatim): "dale" — approving the recommended order, step 1: fix the L8 follow-ups on this branch before opening the PR.
- L10 T5 evidence: after 3e17362, `pnpm lint` 0 (same 3 pre-existing warnings), `pnpm typecheck` 0, `pnpm test --run` 0, `pnpm build` 0. `perspective` was removed because game.css has no 3D transforms; it only turned `.game-container` into the containing block of its fixed controls. Not visually verified: game, lobby, history, stats and home-with-banner still need the manual pass at the four sizes (plan step 2). Risk: item 6 (CSS layout, no test catches a visual regression), covered by that manual pass. Slice boundary: the branch is ~9.5k changed lines since origin/master because it is stacked on test/frontend-suite (PR #94); its own diff is T1-T5 only.
