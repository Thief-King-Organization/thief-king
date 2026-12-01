import { beforeEach, describe, expect, it, vi } from "vitest";
import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter, Route, Routes, useLocation } from "react-router-dom";
import PlayerStats from "./PlayerStats";
import type { PlayerStatsDTO } from "../../services/user";

type StatsHook = { stats: PlayerStatsDTO | null; status: string; error: string | null };

const m = vi.hoisted(() => ({ hook: {} as StatsHook, refetch: vi.fn() }));

vi.mock("../../hooks/usePlayersStats", () => ({
  usePlayerStats: () => ({ ...m.hook, refetch: m.refetch }),
}));

function Location() {
  return <div data-testid="location">{useLocation().pathname}</div>;
}

function renderStats() {
  return render(
    <MemoryRouter initialEntries={["/player/stats"]}>
      <Routes>
        <Route path="*" element={<><PlayerStats /><Location /></>} />
      </Routes>
    </MemoryRouter>,
  );
}

const location = () => screen.getByTestId("location").textContent;

function stats(overrides: Partial<PlayerStatsDTO> = {}): PlayerStatsDTO {
  return {
    gamesPlayed: 12,
    gamesWon: 7,
    winRate: 58.333,
    bestScore: 140,
    averageScore: 61.25,
    podiumsTotal: 9,
    achievements: [
      { code: "A", title: "Rey", description: "Gana 5", icon: "crown", unlocked: true },
      { code: "B", title: "Rico", description: "Suma 100", icon: "coins", unlocked: true },
      { code: "C", title: "Misterio", description: "Algo raro", icon: "unknown", unlocked: true },
      { code: "D", title: "Bloqueado", description: "Aún no", icon: "trophy", unlocked: false },
    ],
    ...overrides,
  };
}

const statValue = (label: string) => screen.getByText(label).nextElementSibling?.textContent;

describe("PlayerStats", () => {
  beforeEach(() => {
    vi.resetAllMocks();
    m.hook = { stats: stats(), status: "ready", error: null };
  });

  it.each(["idle", "loading"])("shows the loader while %s", (status) => {
    m.hook = { stats: null, status, error: null };
    renderStats();
    expect(screen.getByText("Consultando tu historial de golpes...")).toBeInTheDocument();
  });

  it("shows the error and retries or goes back", async () => {
    const user = userEvent.setup({ delay: null });
    m.hook = { stats: null, status: "error", error: "Servidor caído" };
    renderStats();

    expect(screen.getByRole("heading", { name: "No se pudieron cargar las estadísticas" })).toBeInTheDocument();
    expect(screen.getByText("Servidor caído")).toBeInTheDocument();

    await user.click(screen.getByRole("button", { name: "Reintentar" }));
    expect(m.refetch).toHaveBeenCalledTimes(1);

    await user.click(screen.getByRole("button", { name: "← Volver al perfil" }));
    expect(location()).toBe("/profile");
  });

  it("shows a fallback message when ready without stats", () => {
    m.hook = { stats: null, status: "ready", error: null };
    renderStats();
    expect(screen.getByText("No se pudieron cargar las estadísticas.")).toBeInTheDocument();
  });

  it("shows the formatted stats", () => {
    renderStats();
    expect(statValue("Victorias")).toBe("7");
    expect(statValue("Tasa de victoria")).toBe("58.3%");
    expect(statValue("Mejor puntuación")).toBe("140");
    expect(statValue("Partidas jugadas")).toBe("12");
    expect(statValue("Puntuación media")).toBe("61.3");
    expect(statValue("Podios")).toBe("9");
  });

  it("shows the achievement count and icons, locking the locked ones", () => {
    renderStats();
    expect(screen.getByText("3/4")).toBeInTheDocument();
    const icon = (title: string) =>
      screen.getByText(title).closest("article")?.querySelector(".player-achievement-icon")?.textContent;
    expect(icon("Rey")).toBe("♛");
    expect(icon("Rico")).toBe("💰");
    expect(icon("Misterio")).toBe("✦");
    expect(icon("Bloqueado")).toBe("🔒");
    expect(screen.getByText("Aún no")).toBeInTheDocument();
  });

  it("handles a player without achievements", () => {
    m.hook.stats = stats({ achievements: [] });
    renderStats();
    expect(screen.getByText("0/0")).toBeInTheDocument();
  });

  it("navigates back to the profile and home", async () => {
    const user = userEvent.setup({ delay: null });
    renderStats();
    await user.click(screen.getByRole("button", { name: "← VOLVER AL PERFIL" }));
    expect(location()).toBe("/profile");
    await user.click(screen.getByRole("button", { name: "VOLVER A LA GUARIDA" }));
    expect(location()).toBe("/home");
  });
});
