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

- T1 [S4,S5,S6] Shared tokens + root scaling in `styles/index.css`, Electron min size, remove `App.css` — inline — commit: _
- T2 [S1,S2,S3,S4,S5,S7] Game screens: `game.css`, `game-chat.css`, `sound-settings.css`, `game-ranking.css`, `lobby.css` (+ `pages/game/**` TSX only if a wrapper is required) — worker — commit: _
- T3 [S3,S4,S5,S7] Other pages: `auth.css`, `home.css`, `games.css`, `history.css`, `profile.css`, `player-stats.css`, `modal.css` — worker — commit: _
- T4 [S1-S7] Full checks, screenshots at the four sizes, independent verify — inline — commit: _

## Log

- L1 (user, verbatim): "me gustaria que se hiciera una revision de apartado estetico de la aplicacion, sobre todo me refiero a la disposicion de los botones que ahora mismo no se adapta bien a los distintos tamaños de las pantallas"
- L2 Review (read-only, explorer + login screenshots): fixed 1000×620 game stage with `100vh`/`overflow:hidden` and no `@media` in `game.css`; overlapping fixed/absolute corner controls; `100vh`+`overflow:hidden` on home/lobby/history/stats; only phone-width breakpoints (600/768/900), no `max-height` or large-screen queries; ~13 independent button classes (heights 42/44/46); Electron window has no min size; `App.css` unused. Login card clipped at 1024×600.
- L3 Proposed plan: (1) scale the game table to the viewport and order corners, (2) `min-height:100dvh` + scroll and `max-height` breakpoints, (3) shared button system with size variables, (4) Electron min size + large-screen breakpoints.
- L4 (user, verbatim): "venga dale con todo"
- L5 Engram unavailable in this session: no memory mirror.
