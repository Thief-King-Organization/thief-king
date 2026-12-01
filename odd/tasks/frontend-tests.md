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

- T1 [S2,S3,S4] Infra (vitest config, setup, scripts, tsconfig types) + `services/api.ts` tests + its fix — inline — commit: 39b9882
- T2 [S1,S2,S3] `services/*` (except api), `utils/*`, `auth/*`, `routes/*`, `constants/*` tests + gameRanking fix — worker — commit: b7bf712
- T3 [S1,S2,S3] `hooks/game/**` tests (useGame, useBetting, usePlayingCard, useTurnBanner, chat) + their fixes — worker — commit: 78c0c8c
- T4 [S1,S2] `hooks/*.ts` (non-game), `realtime/*`, `context/*` tests — worker — commit: 32b9e57
- T5 [S1,S2] `components/*` and `pages/**` tests (forms, modals, game page wiring incl. `isMyPlayTurn`) — worker — commit: 96465a9
- T6 [S4] Full suite + lint + build, README test section — inline — commit: e9de42e

## Log

- L1 (user, verbatim): "venga haz una implementacion completa de los test frintend"
- L2 (user, earlier session, verbatim): "a ver, vamos a aplicar buenas practicas, si dices que faltan test pues faltan test o que se te ocurre"
- L3 Decision: Vitest 5 + @testing-library/react 16 + jsdom; electron/* changes and untracked lockfiles are out of scope and stay uncommitted.
- L5 (user): commit identity chosen: antonio-mz <antmonlop4@alum.us.es> (repo-local git config).
- L6 (user, verbatim): "los cambios de electron son mios, deberian de ir en otro commit, lo suyo es que esten en otra pr, pero como son cambios que estan relacionado con el front deberiamos de subirlo junto con estos." → committed separately on this branch as b813e34.
- L7 (user, verbatim): "a no espera, son cosas distintas, analizalo pero van aparte. los archivos sin trackear no se que son" → electron commit moved to its own branch `build/electron-linux` (a62d68d, based on origin/master) and removed from this branch. Untracked files: `.atl/` ignored (3c3bb8c), empty `backend/pnpm-lock.yaml` deleted, `frontend/pnpm-workspace.yaml` committed (791a418).
- L8 Evidence: T2 118 tests, RED 7/18 gameRanking vs HEAD (401/403 rethrow cannot fail on HEAD: HEAD never retried). T3 113 tests, RED 13 failing vs HEAD for all S3 hook rules. T4 121 tests (characterization, no S3 rule). Combined run 28 files / 352 tests pass; eslint 0 errors; tsc clean outside T5 files. Worker note: MusicProvider crossfade interrupt pauses the incoming track (possible latent bug, not pinned). Slice boundary: test commits exceed ~400 lines (mostly test code); delivery shape decided at publish time.
- L9 Native review: whole range 24fcbb0..HEAD rejected (lens_context_budget_exceeded, no lineage). High-risk infra commit 39b9882 reviewed alone (risk+reliability) → approved, lineage review-8b2b4640ea972650 burned. Advisories (non-blocking): R3-001 no engines field while jsdom 31/vitest 5 need Node >=22.12/24; R3-002 vitest/globals + jest-dom types leak into app tsconfig; R3-003 auth:logout listener not removed if assertion throws (api.test.ts:80-100).
- L10 Independent verify (gentle-ai-verify): S1-S4 met, no blockers. 51 files / 577 tests pass; lint 0 errors; tsc clean; build ok; coverage 98.65% stmts / 94.69% branches. RED reproduced for every S3 rule (25 failures vs pre-fix sources; 401/403 rethrow cannot go RED, see L8). Lockfile: +98 packages, no removals, no version changes; runtime deps unchanged. Advisories: class-based selectors in a few page tests; PlayerStatsParts 76% stmts.
- L4 Evidence: `api.test.ts` empty-body case fails against HEAD `api.ts` (RED) and passes with the fix (9/9).
- L11 (user, verbatim): "diria que si, que me recomiendas??" → applied review advisories R3-001 (engines `^22.22.2 || ^24.15.0 || >=26`), R3-002 (tests excluded from tsconfig.app.json, new tsconfig.test.json, solution tsconfig.json, `pnpm typecheck` = `tsc -b`, vitest globals off since every test imports from vitest), R3-003 (try/finally around auth:logout listener). Evidence: probe using `vi` in app code → 0 errors with old app config, 2 errors with new; typecheck exit 0; 577/577 tests; lint 0 errors; build ok.
