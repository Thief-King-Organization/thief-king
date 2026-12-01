import { beforeEach, describe, expect, it, vi } from "vitest";
import { render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter, Route, Routes, useLocation } from "react-router-dom";
import Games from "./Games";
import type { PublicGame } from "../services/games";

const m = vi.hoisted(() => ({
  hook: { games: [] as PublicGame[], status: "ready", wsConnected: true },
  joinGame: vi.fn(),
  joinGameByCode: vi.fn(),
}));

vi.mock("../hooks/usePublicGames", () => ({
  usePublicGames: () => m.hook,
}));
vi.mock("../services/games", () => ({
  joinGame: m.joinGame,
  joinGameByCode: m.joinGameByCode,
}));

function Location() {
  return <div data-testid="location">{useLocation().pathname}</div>;
}

function renderGames() {
  return render(
    <MemoryRouter initialEntries={["/games/public"]}>
      <Routes>
        <Route path="*" element={<><Games /><Location /></>} />
      </Routes>
    </MemoryRouter>,
  );
}

const location = () => screen.getByTestId("location").textContent;

function game(overrides: Partial<PublicGame> = {}): PublicGame {
  return {
    id: 3,
    maxJugadores: 4,
    numRondas: 5,
    jugadoresActuales: 2,
    anfitrion: "bob",
    scoringMethod: "CLASSIC",
    ...overrides,
  };
}

describe("Games", () => {
  beforeEach(() => {
    vi.resetAllMocks();
    m.hook = { games: [], status: "ready", wsConnected: true };
  });

  it.each([
    ["idle", true, "Conectando..."],
    ["loading", true, "Buscando..."],
    ["error", true, "Error de Red"],
    ["ready", true, "En línea"],
    ["ready", false, "Desconectado"],
  ])("shows the connection badge for status %s (ws %s)", (status, wsConnected, label) => {
    m.hook = { games: [], status, wsConnected };
    renderGames();
    expect(screen.getByText(label)).toBeInTheDocument();
  });

  it("shows the empty state when there are no games and offers to create one", async () => {
    const user = userEvent.setup({ delay: null });
    renderGames();
    expect(screen.getByText("El gremio está en silencio")).toBeInTheDocument();
    await user.click(screen.getByRole("button", { name: "Crear Nueva Sala" }));
    expect(location()).toBe("/home");
  });

  it("does not show the empty state while loading", () => {
    m.hook = { games: [], status: "loading", wsConnected: false };
    renderGames();
    expect(screen.queryByText("El gremio está en silencio")).not.toBeInTheDocument();
  });

  it("lists games with host, mode, capacity and rounds", () => {
    m.hook.games = [
      game(),
      game({ id: 4, anfitrion: "eva", scoringMethod: "THIEF_COUNT", jugadoresActuales: 4, numRondas: 7 }),
      game({ id: 5, anfitrion: "leo", scoringMethod: undefined }),
    ];
    renderGames();

    const items = screen.getAllByRole("listitem");
    expect(items).toHaveLength(3);

    expect(within(items[0]).getByText("Sala de bob")).toBeInTheDocument();
    expect(within(items[0]).getByText("Clásico")).toBeInTheDocument();
    expect(within(items[0]).getByText("2 / 4 Ladrones - 5 Rondas")).toBeInTheDocument();
    expect(within(items[0]).getByRole("button", { name: "UNIRSE" })).toBeEnabled();

    expect(within(items[1]).getByText("Recuento del ladrón")).toBeInTheDocument();
    expect(within(items[1]).getByRole("button", { name: "LLENA" })).toBeDisabled();

    expect(within(items[2]).getByText("Clásico")).toBeInTheDocument();
  });

  it("joins a public game and goes to its lobby", async () => {
    const user = userEvent.setup({ delay: null });
    m.hook.games = [game()];
    m.joinGame.mockResolvedValue(undefined);
    renderGames();

    await user.click(within(screen.getByRole("listitem")).getByRole("button", { name: "UNIRSE" }));

    expect(m.joinGame).toHaveBeenCalledWith(3);
    await waitFor(() => expect(location()).toBe("/lobby/3"));
  });

  it("shows a pending state while joining and recovers on failure", async () => {
    const user = userEvent.setup({ delay: null });
    m.hook.games = [game()];
    let reject!: (e: unknown) => void;
    m.joinGame.mockReturnValue(new Promise((_, r) => (reject = r)));
    renderGames();

    const item = screen.getByRole("listitem");
    await user.click(within(item).getByRole("button", { name: "UNIRSE" }));
    expect(within(item).getByRole("button", { name: "UNIENDO..." })).toBeDisabled();

    reject(new Error("fail"));
    expect(await within(item).findByRole("button", { name: "UNIRSE" })).toBeEnabled();
    expect(location()).toBe("/games/public");
  });

  describe("private code", () => {
    it("keeps the join button disabled until the code has 10 characters", async () => {
      const user = userEvent.setup({ delay: null });
      renderGames();
      const input = screen.getByPlaceholderText("CÓDIGO...");
      const button = screen.getByRole("button", { name: "UNIRSE" });

      expect(input).toHaveAttribute("maxLength", "10");
      expect(button).toBeDisabled();
      await user.type(input, "abcdefghi");
      expect(button).toBeDisabled();
      await user.type(input, "j");
      expect(button).toBeEnabled();
    });

    it("joins with the trimmed upper-case code", async () => {
      const user = userEvent.setup({ delay: null });
      m.joinGameByCode.mockResolvedValue({ gameId: 9 });
      renderGames();

      await user.type(screen.getByPlaceholderText("CÓDIGO..."), "abcdefghij");
      await user.click(screen.getByRole("button", { name: "UNIRSE" }));

      expect(m.joinGameByCode).toHaveBeenCalledWith("ABCDEFGHIJ");
      await waitFor(() => expect(location()).toBe("/lobby/9"));
    });

    it("rejects a code that is shorter than 10 characters once trimmed", async () => {
      const user = userEvent.setup({ delay: null });
      renderGames();

      await user.type(screen.getByPlaceholderText("CÓDIGO..."), "abcdefgh  ");
      await user.click(screen.getByRole("button", { name: "UNIRSE" }));

      expect(screen.getByText("El código debe tener 10 caracteres.")).toBeInTheDocument();
      expect(m.joinGameByCode).not.toHaveBeenCalled();
    });

    it("shows a pending state and an error when the code is rejected", async () => {
      const user = userEvent.setup({ delay: null });
      let reject!: (e: unknown) => void;
      m.joinGameByCode.mockReturnValue(new Promise((_, r) => (reject = r)));
      renderGames();

      await user.type(screen.getByPlaceholderText("CÓDIGO..."), "abcdefghij");
      await user.click(screen.getByRole("button", { name: "UNIRSE" }));
      expect(screen.getByRole("button", { name: "UNIENDO..." })).toBeDisabled();

      reject({ status: 404 });
      expect(await screen.findByText("No se pudo unir. Revisa el código.")).toBeInTheDocument();
      expect(screen.getByRole("button", { name: "UNIRSE" })).toBeEnabled();
      expect(location()).toBe("/games/public");
    });
  });

  it("goes back home", async () => {
    const user = userEvent.setup({ delay: null });
    renderGames();
    await user.click(screen.getByRole("button", { name: /Volver/ }));
    expect(location()).toBe("/home");
  });
});
