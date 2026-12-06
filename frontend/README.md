# React + TypeScript + Vite

This template provides a minimal setup to get React working in Vite with HMR and some ESLint rules.

## Tests

The frontend uses [Vitest](https://vitest.dev/) with [React Testing Library](https://testing-library.com/docs/react-testing-library/intro/) and jsdom.

```bash
pnpm test           # run the whole suite once
pnpm test:watch     # re-run affected tests on change
pnpm test:coverage  # run once and write a V8 coverage report to coverage/
pnpm typecheck      # type-check app, tests and Vite config (tsc -b)
```

The test toolchain needs Node `^22.22.2 || ^24.15.0 || >=26` (see `engines` in `package.json`).

CI runs these same commands on every pull request and on pushes to `develop` and `master`
(`.github/workflows/ci.yml`), so a red check locally is a red check in the PR.

Conventions:

- Tests live next to the module they cover as `<module>.test.ts(x)`.
- Test through the public interface: exported functions, `renderHook` results, or the rendered DOM with `screen` queries and `@testing-library/user-event`.
- Mock the network (`fetch`, `services/*`) and STOMP (`realtime/stompClient`) at the module boundary with `vi.mock`/`vi.stubGlobal`.
- Use fake timers (`vi.useFakeTimers`) for delays; never wait in real time.
- Global setup lives in `src/test/setup.ts` (jest-dom matchers, DOM cleanup, cleared storage).
- Import test APIs explicitly (`import { describe, it, expect, vi } from "vitest"`). Test types live in `tsconfig.test.json`; `tsconfig.app.json` excludes test files so application code cannot use test-only globals.

Currently, two official plugins are available:

- [@vitejs/plugin-react](https://github.com/vitejs/vite-plugin-react/blob/main/packages/plugin-react) uses [Babel](https://babeljs.io/) (or [oxc](https://oxc.rs) when used in [rolldown-vite](https://vite.dev/guide/rolldown)) for Fast Refresh
- [@vitejs/plugin-react-swc](https://github.com/vitejs/vite-plugin-react/blob/main/packages/plugin-react-swc) uses [SWC](https://swc.rs/) for Fast Refresh

## React Compiler

The React Compiler is not enabled on this template because of its impact on dev & build performances. To add it, see [this documentation](https://react.dev/learn/react-compiler/installation).

## Expanding the ESLint configuration

If you are developing a production application, we recommend updating the configuration to enable type-aware lint rules:

```js
export default defineConfig([
  globalIgnores(['dist']),
  {
    files: ['**/*.{ts,tsx}'],
    extends: [
      // Other configs...

      // Remove tseslint.configs.recommended and replace with this
      tseslint.configs.recommendedTypeChecked,
      // Alternatively, use this for stricter rules
      tseslint.configs.strictTypeChecked,
      // Optionally, add this for stylistic rules
      tseslint.configs.stylisticTypeChecked,

      // Other configs...
    ],
    languageOptions: {
      parserOptions: {
        project: ['./tsconfig.node.json', './tsconfig.app.json'],
        tsconfigRootDir: import.meta.dirname,
      },
      // other options...
    },
  },
])
```

You can also install [eslint-plugin-react-x](https://github.com/Rel1cx/eslint-react/tree/main/packages/plugins/eslint-plugin-react-x) and [eslint-plugin-react-dom](https://github.com/Rel1cx/eslint-react/tree/main/packages/plugins/eslint-plugin-react-dom) for React-specific lint rules:

```js
// eslint.config.js
import reactX from 'eslint-plugin-react-x'
import reactDom from 'eslint-plugin-react-dom'

export default defineConfig([
  globalIgnores(['dist']),
  {
    files: ['**/*.{ts,tsx}'],
    extends: [
      // Other configs...
      // Enable lint rules for React
      reactX.configs['recommended-typescript'],
      // Enable lint rules for React DOM
      reactDom.configs.recommended,
    ],
    languageOptions: {
      parserOptions: {
        project: ['./tsconfig.node.json', './tsconfig.app.json'],
        tsconfigRootDir: import.meta.dirname,
      },
      // other options...
    },
  },
])
```
