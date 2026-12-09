import { describe, expect, it, vi } from "vitest";
import { render, screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { RoundScoreSummary } from "./RoundScoreSummary";
import type { RoundScoreDTO } from "../../services/game";

function score(overrides: Partial<RoundScoreDTO> = {}): RoundScoreDTO {
  return {
    alias: "ana",
    bet: 2,
    wonTricks: 2,
    roundBasePoints: 20,
    trickBonusPoints: 10,
    roundTotalPoints: 30,
    accumulatedScore: 50,
    isWinner: true,
    ...overrides,
  };
}

const scores = [
  score(),
  score({ alias: "bea", isWinner: true }),
  score({
    alias: "carl",
    bet: 1,
    wonTricks: 0,
    roundBasePoints: -10,
    trickBonusPoints: 0,
    roundTotalPoints: -10,
    accumulatedScore: -5,
    isWinner: false,
  }),
];

describe("RoundScoreSummary", () => {
  it("shows the round number and the winners", () => {
    render(<RoundScoreSummary roundScores={scores} roundNumber={4} duration={30000} onDismiss={vi.fn()} />);
    const dialog = screen.getByRole("dialog", { name: "Resumen de Puntos" });
    expect(within(dialog).getByText("Ronda 4")).toBeInTheDocument();
    expect(within(dialog).getByText("ana, bea")).toBeInTheDocument();
  });

  it("shows a fallback when nobody won", () => {
    render(
      <RoundScoreSummary
        roundScores={[score({ isWinner: false })]}
        roundNumber={1}
        duration={1000}
        onDismiss={vi.fn()}
      />,
    );
    expect(screen.getByText("¿Nadie? Que decepción...")).toBeInTheDocument();
  });

  it("renders a signed row per player", () => {
    render(<RoundScoreSummary roundScores={scores} roundNumber={4} duration={30000} onDismiss={vi.fn()} />);
    const rows = screen.getAllByRole("row");
    expect(rows).toHaveLength(4);

    const cells = (i: number) => within(rows[i]).getAllByRole("cell").map((c) => c.textContent);
    expect(cells(1)).toEqual(["ana", "2", "2", "+20", "+10", "+30", "+50"]);
    expect(cells(3)).toEqual(["carl", "1", "0", "-10", "—", "-10", "-5"]);
  });

  it("dismisses from the button and the overlay but not from inside the panel", async () => {
    const user = userEvent.setup({ delay: null });
    const onDismiss = vi.fn();
    render(<RoundScoreSummary roundScores={scores} roundNumber={4} duration={30000} onDismiss={onDismiss} />);

    await user.click(screen.getByRole("dialog"));
    expect(onDismiss).not.toHaveBeenCalled();

    await user.click(screen.getByRole("button", { name: "Continuar" }));
    expect(onDismiss).toHaveBeenCalledTimes(1);

    await user.click(screen.getByRole("dialog").parentElement as HTMLElement);
    expect(onDismiss).toHaveBeenCalledTimes(2);
  });
});
