import { describe, expect, it, vi } from "vitest";
import { fireEvent, render, screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { GameCard, HistoryEmpty, HistoryError, HistoryFilters } from "./HistoryParts";
import type { GameHistoryDTO } from "../../services/history";

function historyGame(overrides: Partial<GameHistoryDTO> = {}): GameHistoryDTO {
  return {
    gameId: 1,
    endDate: "2024-03-15T12:00:00Z",
    scoringMethod: "CLASSIC",
    numRounds: 8,
    myRanking: 2,
    myScore: 45,
    participants: [
      { alias: "bea", ranking: 2, finalScore: 45 },
      { alias: "carl", ranking: 3, finalScore: 10 },
      { alias: "ana", ranking: 1, finalScore: 80 },
    ],
    achievements: [
      { title: "Maestro de bazas", alias: "ana", value: 5, description: "bazas" },
      { title: "Mayor botín", alias: "ana", value: 80, description: "puntos" },
      { title: "Rey del desastre", alias: "carl", value: -5, description: "puntos" },
      { title: "Raro", alias: "bea", value: 1, description: "vez" },
    ],
    ...overrides,
  };
}

describe("HistoryFilters", () => {
  function renderFilters() {
    const props = {
      from: "2024-01-01",
      to: "2024-02-01",
      playerAlias: "bea",
      onFromChange: vi.fn(),
      onToChange: vi.fn(),
      onAliasChange: vi.fn(),
      onSearch: vi.fn(),
      onReset: vi.fn(),
    };
    const { container } = render(<HistoryFilters {...props} />);
    const [from, to] = Array.from(container.querySelectorAll('input[type="date"]')) as HTMLInputElement[];
    return { props, from, to };
  }

  it("shows the current filter values", () => {
    const { from, to } = renderFilters();
    expect(from).toHaveValue("2024-01-01");
    expect(to).toHaveValue("2024-02-01");
    expect(screen.getByPlaceholderText("Alias...")).toHaveValue("bea");
  });

  it("reports each change and the search/reset actions", async () => {
    const user = userEvent.setup({ delay: null });
    const { props, from, to } = renderFilters();

    fireEvent.change(from, { target: { value: "2024-01-05" } });
    expect(props.onFromChange).toHaveBeenCalledWith("2024-01-05");
    fireEvent.change(to, { target: { value: "2024-02-09" } });
    expect(props.onToChange).toHaveBeenCalledWith("2024-02-09");
    fireEvent.change(screen.getByPlaceholderText("Alias..."), { target: { value: "eva" } });
    expect(props.onAliasChange).toHaveBeenCalledWith("eva");

    await user.click(screen.getByRole("button", { name: "Buscar" }));
    expect(props.onSearch).toHaveBeenCalledTimes(1);
    await user.click(screen.getByRole("button", { name: "Limpiar" }));
    expect(props.onReset).toHaveBeenCalledTimes(1);
  });
});

describe("GameCard", () => {
  it("shows the date, mode and rounds collapsed", () => {
    render(<GameCard game={historyGame()} />);
    const header = screen.getByRole("button", { name: /15 de marzo de 2024/ });
    expect(header).toHaveTextContent("Clásico");
    expect(header).toHaveTextContent("8 rondas");
    expect(screen.queryByText("Tu puesto")).not.toBeInTheDocument();
  });

  it("shows an unknown scoring method as is", () => {
    render(<GameCard game={historyGame({ scoringMethod: "CUSTOM" })} />);
    expect(screen.getByText("CUSTOM")).toBeInTheDocument();
  });

  it("expands to show my result and participants sorted by ranking with their achievements", async () => {
    const user = userEvent.setup({ delay: null });
    render(<GameCard game={historyGame()} />);

    await user.click(screen.getByRole("button", { name: /15 de marzo de 2024/ }));

    expect(screen.getByText("# 2")).toBeInTheDocument();
    expect(screen.getByText("45", { selector: ".history-stat-value" })).toBeInTheDocument();

    const rows = within(screen.getByRole("table")).getAllByRole("row").slice(1);
    expect(rows.map((r) => within(r).getAllByRole("cell")[0].textContent)).toEqual(["1", "2", "3"]);
    expect(rows[0]).toHaveTextContent("ana");
    expect(rows[0]).toHaveTextContent("80");

    const badges = (row: HTMLElement) => within(row).queryAllByRole("button").map((b) => b.textContent);
    expect(badges(rows[0])).toEqual(["⚔", "💰"]);
    expect(badges(rows[1])).toEqual(["✦"]);
    expect(badges(rows[2])).toEqual(["☠"]);
    expect(rows[0]).toHaveTextContent("5 bazas");

    await user.click(screen.getByRole("button", { name: /15 de marzo de 2024/ }));
    expect(screen.queryByText("Tu puesto")).not.toBeInTheDocument();
  });

  it("shows participants without achievements when the list is missing", async () => {
    const user = userEvent.setup({ delay: null });
    render(<GameCard game={historyGame({ achievements: undefined as unknown as [] })} />);
    await user.click(screen.getByRole("button", { name: /15 de marzo de 2024/ }));
    const rows = within(screen.getByRole("table")).getAllByRole("row").slice(1);
    rows.forEach((r) => expect(within(r).queryAllByRole("button")).toHaveLength(0));
  });
});

describe("HistoryEmpty / HistoryError", () => {
  it("shows the empty message", () => {
    render(<HistoryEmpty />);
    expect(screen.getByText("No hay golpes registrados")).toBeInTheDocument();
  });

  it("shows the error message and retries", async () => {
    const user = userEvent.setup({ delay: null });
    const onRetry = vi.fn();
    render(<HistoryError message="Falló" onRetry={onRetry} />);
    expect(screen.getByText("Falló")).toBeInTheDocument();
    await user.click(screen.getByRole("button", { name: "Reintentar" }));
    expect(onRetry).toHaveBeenCalledTimes(1);
  });
});
