import { describe, expect, it } from "vitest";
import { existsSync, readFileSync } from "node:fs";
import { resolve } from "node:path";

// The CI workflow is the only thing that runs the suite on a change nobody ran
// locally, so its contract is pinned here: a step silently dropped, a check that
// can no longer fail, or a trigger narrowed by accident breaks this test first.
// Vitest runs with `frontend/` as cwd; the fallback keeps the file findable if it
// is ever invoked from the repository root instead.
const WORKFLOW_CANDIDATES = [
  resolve(process.cwd(), "../.github/workflows/ci.yml"),
  resolve(process.cwd(), ".github/workflows/ci.yml"),
];
const workflowPath =
  WORKFLOW_CANDIDATES.find((candidate) => existsSync(candidate)) ?? WORKFLOW_CANDIDATES[0];
const workflow = readFileSync(workflowPath, "utf8");

const GATING_COMMANDS = ["pnpm lint", "pnpm typecheck", "pnpm test", "pnpm build"];

describe("CI workflow contract", () => {
  it.each(GATING_COMMANDS)("runs %s", (command) => {
    expect(workflow).toContain(`run: ${command}`);
  });

  it("installs the locked dependency tree", () => {
    expect(workflow).toContain("run: pnpm install --frozen-lockfile");
  });

  it("never swallows a failure", () => {
    expect(workflow).not.toContain("continue-on-error");
    expect(workflow).not.toContain("|| true");
    expect(workflow).not.toContain("set +e");
  });

  it("triggers on every pull request and on pushes to the long-lived branches", () => {
    expect(workflow).toMatch(/^on:\n( {2}pull_request:)/m);
    expect(workflow).toMatch(/push:\n {4}branches:\n {6}- develop\n {6}- master/);
  });

  it("does not narrow runs with a path filter", () => {
    // Everything between the trigger block and the next top-level key.
    const triggers = workflow.slice(workflow.indexOf("\non:"), workflow.indexOf("\nconcurrency:"));
    expect(triggers).not.toContain("paths");
  });

  it("cancels superseded pull-request runs but never a push run", () => {
    expect(workflow).toContain(
      "cancel-in-progress: ${{ github.event_name == 'pull_request' }}",
    );
  });

  it("caches the lockfile the install step reads", () => {
    expect(workflow).toContain("cache: pnpm");
    expect(workflow).toContain("cache-dependency-path: frontend/pnpm-lock.yaml");
  });

  it("requests read-only repository access and no secrets", () => {
    expect(workflow).toMatch(/permissions:\n {2}contents: read/);
    expect(workflow).not.toContain("secrets.");
  });
});
