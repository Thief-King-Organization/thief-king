# Tasks: Fix Sound Playback Bugs

## Review Workload Forecast

| Field | Value |
|-------|-------|
| Estimated changed lines | ~25-35 (net) across 4 files |
| 400-line budget risk | Low |
| Chained PRs recommended | No |
| Suggested split | Single PR |
| Delivery strategy | single-pr |
| Chain strategy | pending |

Decision needed before apply: No
Chained PRs recommended: No
Chain strategy: pending
400-line budget risk: Low

### Suggested Work Units

| Unit | Goal | Likely PR | Notes |
|------|------|-----------|-------|
| 1 | All three bug fixes (hook + 3 consumers) | PR 1 | Atomic, low risk, single concern (SFX reliability) |

## Phase 1: Hook Infrastructure — `useSoundEffect.ts`

- [x] 1.1 Add `suppressPlayErrors?: boolean` field to `UseSoundEffectOptions` interface (default `false`)
- [x] 1.2 Guard `audio.onended` handler with `if (audioRef.current === audio)` before clearing refs and calling `restore()`
- [x] 1.3 Guard `audio.play().catch()` handler with `if (audioRef.current === audio)`; when `suppressPlayErrors` is `true` and `error.name === "NotAllowedError"`, skip `console.error`
- [x] 1.4 Destructure `suppressPlayErrors` from options and add it to the `useCallback` dependency array for `play`

## Phase 2: Wire Suppression in `useTurnBanner.ts`

- [x] 2.1 Pass `suppressPlayErrors: true` to the `useSoundEffect({ ... })` call so `NotAllowedError` from WebSocket-triggered plays is silent

## Phase 3: Async Gap — Play Before `await`

- [x] 3.1 In `frontend/src/hooks/game/usePlayingCard.ts`, move `playPlayCard()` to run BEFORE `await playCardAction(...)` inside `confirmPlayCard`'s `try` block (preserve gesture token)
- [x] 3.2 In `frontend/src/pages/Home.tsx`, move `playCreateGame()` to run BEFORE `await createGame({ ... })` inside `handleCreateGame`'s `try` block (preserve gesture token)

## Phase 4: Verification

- [x] 4.1 Run `npx tsc --noEmit` (or the project's `typecheck` script) in `frontend/` and confirm zero errors across all four modified files
- [x] 4.2 Manually verify: rapid double-click of "play card" leaves no orphaned audio; turn change with no prior click produces no console error; slow-network card play triggers SFX immediately on click
