import { beforeEach, describe, expect, it, vi } from "vitest";
import { fireEvent, render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter, Route, Routes, useLocation } from "react-router-dom";
import History from "./History";
import type { GameHistoryDTO, HistoryFilters } from "../../services/history";

type HistoryHook = {
  games: GameHistoryDTO[];
  status: string;
  error: string | null;
  filters: HistoryFilters;
};

const m = vi.hoisted(() => ({
  hook: {} as HistoryHook,
  setFromDate: vi.fn(),
  setToDate: vi.fn(),
  setPlayerAlias: vi.fn(),
  refetch: vi.fn(),
}));

vi.mock("../../hooks/useHistory", () => ({
  useHistory: () => ({
    ...m.hook,
    setFromDate: m.setFromDate,
    setToDate: m.setToDate,
    setPlayerAlias: m.setPlayerAlias,
    refetch: m.refetch,
  }),
}));

function Location() {
  return <div data-testid="location">{useLocation().pathname}</div>;
}

function renderHistory() {
  return render(
    <MemoryRouter initialEntries={["/player/games/history"]}>
      <Routes>
        <Route path="*" element={<><History /><Location /></>} />
      </Routes>
    </MemoryRouter>,
  );
}

const location = () => screen.getByTestId("location").textContent;

function games(count: number): GameHistoryDTO[] {
  return Array.from({ length: count }, (_, i) => ({
    gameId: i + 1,
    endDate: "2024-03-15T12:00:00Z",
    scoringMethod: "CLASSIC",
    numRounds: i + 1,
    myRanking: 1,
    myScore: 10,
    participants: [],
    achievements: [],
  }));
}

const visibleRounds = () =>
  screen.queryAllByText(/^\d+ rondas$/).map((el) => el.textContent);

describe("History", () => {
  beforeEach(() => {
    vi.resetAllMocks();
    m.hook = { games: [], status: "ready", error: null, filters: {} };
  });

  it("shows a loading state", () => {
    m.hook.status = "loading";
    renderHistory();
    expect(screen.getByText("Cargando historial...")).toBeInTheDocument();
  });

  it("shows the error and retries", async () => {
    const user = userEvent.setup({ delay: null });
    m.hook = { ...m.hook, status: "error", error: "Sin conexión" };
    renderHistory();
    expect(screen.getByText("Sin conexión")).toBeInTheDocument();
    await user.click(screen.getByRole("button", { name: "Reintentar" }));
    expect(m.refetch).toHaveBeenCalledTimes(1);
  });

  it("shows a fallback error message", () => {
    m.hook.status = "error";
    renderHistory();
    expect(screen.getByText("Error desconocido")).toBeInTheDocument();
  });

  it("shows the empty state when ready without games", () => {
    renderHistory();
    expect(screen.getByText("No hay golpes registrados")).toBeInTheDocument();
  });

  it("wires the filters to the hook", async () => {
    const user = userEvent.setup({ delay: null });
    m.hook.filters = { playerAlias: "bea" };
    renderHistory();

    const alias = screen.getByPlaceholderText("Alias...");
    expect(alias).toHaveValue("bea");
    fireEvent.change(alias, { target: { value: "eva" } });
    expect(m.setPlayerAlias).toHaveBeenCalledWith("eva");

    await user.click(screen.getByRole("button", { name: "Buscar" }));
    expect(m.refetch).toHaveBeenCalledTimes(1);
  });

  it("resets every filter", async () => {
    const user = userEvent.setup({ delay: null });
    renderHistory();
    await user.click(screen.getByRole("button", { name: "Limpiar" }));
    expect(m.setFromDate).toHaveBeenCalledWith("");
    expect(m.setToDate).toHaveBeenCalledWith("");
    expect(m.setPlayerAlias).toHaveBeenCalledWith("");
    expect(m.refetch).not.toHaveBeenCalled();
  });

  it("paginates five games per page", async () => {
    const user = userEvent.setup({ delay: null });
    m.hook.games = games(7);
    renderHistory();

    const prev = screen.getByRole("button", { name: "Anterior" });
    const next = screen.getByRole("button", { name: "Siguiente" });

    expect(visibleRounds()).toEqual(["1 rondas", "2 rondas", "3 rondas", "4 rondas", "5 rondas"]);
    expect(screen.getByText("1 / 2")).toBeInTheDocument();
    expect(prev).toBeDisabled();
    expect(next).toBeEnabled();

    await user.click(next);
    expect(visibleRounds()).toEqual(["6 rondas", "7 rondas"]);
    expect(screen.getByText("2 / 2")).toBeInTheDocument();
    expect(next).toBeDisabled();
    expect(prev).toBeEnabled();

    await user.click(prev);
    expect(screen.getByText("1 / 2")).toBeInTheDocument();
  });

  it("navigates back to the profile and home", async () => {
    const user = userEvent.setup({ delay: null });
    renderHistory();
    await user.click(screen.getByRole("button", { name: "← VOLVER AL PERFIL" }));
    expect(location()).toBe("/profile");
    await user.click(screen.getByRole("button", { name: "VOLVER A LA GUARIDA" }));
    expect(location()).toBe("/home");
  });
});
