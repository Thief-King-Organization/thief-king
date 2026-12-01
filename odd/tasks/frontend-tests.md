# Frontend test suite

Add a complete automated test suite to `frontend/` (Vitest + React Testing Library + jsdom),
and pin the pending uncommitted game-flow fixes with tests. Branch: `test/frontend-suite`.

## Specs

- S1. "venga haz una implementacion completa de los test frintend" — every testable frontend module
  (services, utils, auth, hooks, components and pages with logic) gets tests through its public
  interface (exported functions, hook return values, rendered DOM and user events).
- S2. "vamos a aplicar buenas practicas, si dices que faltan test pues faltan test" — tests follow
  good practices: behavior-focused, no testing of internal state, network (`fetch`) and STOMP
  mocked at the module boundary, deterministic (fake timers instead of real waits), each test
  isolated (localStorage cleared, mocks restored).
- S3. The pending uncommitted fixes are each pinned by a test that fails without the fix:
  - `apiFetch` returns `undefined` for a 200 response with an empty body.
  - `loadRankingWithRetry` retries up to 8 attempts on empty ranking or transient errors, and
    rethrows 401/403 immediately.
  - `useGame` ignores a stale `getTableState` response that resolves after a newer one, treats the
    `"JUEGO"` phase like `"GAMEPLAY"`, and the hand-preview timeout only moves `HAND_PREVIEW` to `BETTING`.
  - `useBetting` clears the selected bet when my turn ends and clears the error when it starts.
  - `usePlayingCard` clears the selected card / gata-ladrona mode when my turn ends, clears the error
    when it starts, and exposes `isMyPlayTurn` independent of an in-flight play.
- S4. `pnpm test` runs the whole suite once; `pnpm test:watch` and `pnpm test:coverage` exist.
  `pnpm lint` and `pnpm build` keep passing.

## Tasks

- T1 [S2,S3,S4] Infra (vitest config, setup, scripts, tsconfig types) + `services/api.ts` tests + its fix — inline — commit: pending
- T2 [S1,S2,S3] `services/*` (except api), `utils/*`, `auth/*`, `routes/*`, `constants/*` tests + gameRanking fix — worker — commit: pending
- T3 [S1,S2,S3] `hooks/game/**` tests (useGame, useBetting, usePlayingCard, useTurnBanner, chat) + their fixes — worker — commit: pending
- T4 [S1,S2] `hooks/*.ts` (non-game), `realtime/*`, `context/*` tests — worker — commit: pending
- T5 [S1,S2] `components/*` and `pages/**` tests (forms, modals, game page wiring incl. `isMyPlayTurn`) — worker — commit: pending
- T6 [S4] Full suite + lint + build, README test section — inline — commit: pending

## Log

- L1 (user, verbatim): "venga haz una implementacion completa de los test frintend"
- L2 (user, earlier session, verbatim): "a ver, vamos a aplicar buenas practicas, si dices que faltan test pues faltan test o que se te ocurre"
- L3 Decision: Vitest 5 + @testing-library/react 16 + jsdom; electron/* changes and untracked lockfiles are out of scope and stay uncommitted.
- L4 Evidence: `api.test.ts` empty-body case fails against HEAD `api.ts` (RED) and passes with the fix (9/9).
