import { describe, expect, it } from "vitest";
import { render, screen } from "@testing-library/react";
import { Rival } from "./Rival";
import type { PlayerTableStateDTO } from "../../services/game";

function rival(overrides: Partial<PlayerTableStateDTO> = {}): PlayerTableStateDTO {
  return {
    jugadorId: 2,
    alias: "bea",
    jugadorIndex: 1,
    cartasRestantes: 3,
    bazasGanadas: 0,
    apuesta: null,
    esYo: false,
    esTurno: false,
    cartaEnMesa: null,
    ...overrides,
  };
}

describe("Rival", () => {
  it("shows the alias, one card back per remaining card and its seat position", () => {
    const { container } = render(<Rival jugador={rival()} position={{ x: -320, y: 40 }} isActive={false} />);
    expect(screen.getByText("bea")).toBeInTheDocument();
    expect(container.querySelectorAll(".card-back")).toHaveLength(3);
    expect(container.firstChild).toHaveStyle({
      transform: "translate(-50%, -50%) translate(-320px, 40px)",
    });
  });

  it("shows the bet once placed", () => {
    render(<Rival jugador={rival({ apuesta: 2 })} position={{ x: 0, y: 0 }} isActive />);
    expect(screen.getByText("2")).toBeInTheDocument();
  });

  it("does not show a bet before it is placed", () => {
    render(<Rival jugador={rival({ apuesta: null })} position={{ x: 0, y: 0 }} isActive={false} />);
    expect(screen.queryByText("leave_game")).not.toBeInTheDocument();
    expect(screen.queryByText(/^\d+$/)).not.toBeInTheDocument();
  });

  it("marks an inactive player as having left and hides the bet", () => {
    render(<Rival jugador={rival({ inactive: true, apuesta: 2 })} position={{ x: 0, y: 0 }} isActive={false} />);
    expect(screen.getByText("leave_game")).toBeInTheDocument();
    expect(screen.queryByText("2")).not.toBeInTheDocument();
  });

  it("highlights the active player", () => {
    const { container, rerender } = render(
      <Rival jugador={rival()} position={{ x: 0, y: 0 }} isActive />,
    );
    expect(container.firstChild).toHaveClass("player--active");
    rerender(<Rival jugador={rival()} position={{ x: 0, y: 0 }} isActive={false} />);
    expect(container.firstChild).not.toHaveClass("player--active");
  });
});
