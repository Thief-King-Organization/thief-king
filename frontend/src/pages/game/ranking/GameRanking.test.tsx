import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { act, render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter, Route, Routes, useLocation } from "react-router-dom";
import GameRanking from "./GameRanking";
import type { FinalRankingDTO, RoundScoreDTO } from "../../../services/game";

const m = vi.hoisted(() => ({ loadRankingWithRetry: vi.fn() }));

vi.mock("../../../services/gameRanking", async (importOriginal) => ({
  ...(await importOriginal<typeof import("../../../services/gameRanking")>()),
  loadRankingWithRetry: m.loadRankingWithRetry,
}));

function Location() {
  return <div data-testid="location">{useLocation().pathname}</div>;
}

function renderRanking() {
  return render(
    <MemoryRouter initialEntries={["/game/7/ranking"]}>
      <Routes>
        <Route path="/game/:gameId/ranking" element={<GameRanking />} />
        <Route path="*" element={<Location />} />
      </Routes>
    </MemoryRouter>,
  );
}

function score(alias: string, accumulatedScore: number, extra: Partial<RoundScoreDTO> = {}): RoundScoreDTO {
  return {
    alias,
    bet: 0,
    wonTricks: 0,
    roundBasePoints: 0,
    trickBonusPoints: 0,
    roundTotalPoints: 0,
    accumulatedScore,
    isWinner: false,
    ...extra,
  };
}

function ranking(overrides: Partial<FinalRankingDTO> = {}): FinalRankingDTO {
  return {
    gameId: 7,
    totalRounds: 3,
    finalScores: [score("ana", 90), score("bea", 60), score("carl", 30), score("dan", 10, { leftGame: true }), score("eva", 5)],
    achievements: [
      { title: "Maestro de bazas", alias: "ana", value: 5, description: "bazas" },
      { title: "Mayor botín", alias: "bea", value: 40, description: "puntos" },
      { title: "Rey del desastre", alias: "carl", value: -20, description: "puntos" },
      { title: "Otro logro", alias: "dan", value: 1, description: "vez" },
    ],
    ...overrides,
  };
}

const podiumCard = (alias: string) =>
  within(screen.getByRole("region", { name: "Podio final" })).getByText(alias).closest("article") as HTMLElement;

describe("GameRanking", () => {
  beforeEach(() => {
    vi.resetAllMocks();
    vi.spyOn(console, "log").mockImplementation(() => {});
    vi.spyOn(console, "error").mockImplementation(() => {});
  });

  afterEach(() => {
    vi.useRealTimers();
  });

  it("shows a loader and requests the ranking for the numeric game id", () => {
    m.loadRankingWithRetry.mockReturnValue(new Promise(() => {}));
    renderRanking();
    expect(screen.getByText("Preparando el ranking final...")).toBeInTheDocument();
    expect(m.loadRankingWithRetry).toHaveBeenCalledWith(7);
  });

  it("shows the podium, the rest of players and the achievements", async () => {
    m.loadRankingWithRetry.mockResolvedValue(ranking());
    renderRanking();

    expect(await screen.findByRole("heading", { name: "Top de ladrones" })).toBeInTheDocument();

    const podium = within(screen.getByRole("region", { name: "Podio final" }));
    expect(podium.getByText("ana").closest("article")).toHaveTextContent("1ana90 pts");
    expect(podium.getByText("bea").closest("article")).toHaveTextContent("2bea60 pts");
    expect(podium.getByText("carl").closest("article")).toHaveTextContent("3carl30 pts");

    const rest = within(screen.getByRole("region", { name: "Resto de jugadores" }));
    expect(rest.getByText("4.")).toBeInTheDocument();
    expect(rest.getByText("dan")).toBeInTheDocument();
    expect(rest.getByText("leave_game")).toBeInTheDocument();
    expect(rest.getByText("10 pts")).toBeInTheDocument();
    expect(rest.getByText("5.")).toBeInTheDocument();
    expect(rest.getByText("5 pts")).toBeInTheDocument();
    expect(rest.getAllByText("leave_game")).toHaveLength(1);

    const card = (title: string) => screen.getByText(title).closest("article") as HTMLElement;
    expect(card("Maestro de bazas")).toHaveTextContent("⚔Maestro de bazasana5 bazas");
    expect(card("Mayor botín")).toHaveTextContent("💰Mayor botínbea40 puntos");
    expect(card("Rey del desastre")).toHaveTextContent("☠Rey del desastrecarl-20 puntos");
    expect(card("Otro logro")).toHaveTextContent("✦Otro logrodan1 vez");
  });

  it("says there are no more players when there are three or fewer", async () => {
    m.loadRankingWithRetry.mockResolvedValue(
      ranking({ finalScores: [score("ana", 9), score("bea", 3)], achievements: [] }),
    );
    renderRanking();
    expect(await screen.findByText("No hay más jugadores")).toBeInTheDocument();
    expect(screen.queryByText("No hay puntuaciones")).not.toBeInTheDocument();
  });

  it("shows an empty state when the ranking has no scores", async () => {
    m.loadRankingWithRetry.mockResolvedValue(ranking({ finalScores: [], achievements: [] }));
    renderRanking();
    expect(await screen.findByText("No hay puntuaciones")).toBeInTheDocument();
  });

  it("tolerates missing lists in the response", async () => {
    m.loadRankingWithRetry.mockResolvedValue({ gameId: 7, totalRounds: 1 });
    renderRanking();
    expect(await screen.findByText("No hay puntuaciones")).toBeInTheDocument();
  });

  it("logs the error and shows the empty state when loading fails", async () => {
    const error = new Error("down");
    m.loadRankingWithRetry.mockRejectedValue(error);
    renderRanking();
    expect(await screen.findByText("No hay puntuaciones")).toBeInTheDocument();
    expect(console.error).toHaveBeenCalledWith("Error cargando ranking final:", error);
  });

  it("reveals third, second, first and then the rest every 900ms", async () => {
    vi.useFakeTimers();
    m.loadRankingWithRetry.mockResolvedValue(ranking());
    renderRanking();
    await act(async () => {});

    const isRevealed = (alias: string) => podiumCard(alias).classList.contains("top-player--revealed");
    const restRevealed = () =>
      screen.getByRole("region", { name: "Resto de jugadores" }).classList.contains("ranking-rest--revealed");

    expect([isRevealed("carl"), isRevealed("bea"), isRevealed("ana"), restRevealed()]).toEqual([false, false, false, false]);

    act(() => {
      vi.advanceTimersByTime(0);
    });
    expect([isRevealed("carl"), isRevealed("bea"), isRevealed("ana"), restRevealed()]).toEqual([true, false, false, false]);

    act(() => {
      vi.advanceTimersByTime(900);
    });
    expect([isRevealed("bea"), isRevealed("ana")]).toEqual([true, false]);

    act(() => {
      vi.advanceTimersByTime(900);
    });
    expect(isRevealed("ana")).toBe(true);
    expect(restRevealed()).toBe(false);

    act(() => {
      vi.advanceTimersByTime(900);
    });
    expect(restRevealed()).toBe(true);
  });

  it("goes back home", async () => {
    const user = userEvent.setup({ delay: null });
    m.loadRankingWithRetry.mockResolvedValue(ranking());
    renderRanking();
    await user.click(await screen.findByRole("button", { name: "Volver al inicio" }));
    await waitFor(() => expect(screen.getByTestId("location")).toHaveTextContent("/home"));
  });
});
