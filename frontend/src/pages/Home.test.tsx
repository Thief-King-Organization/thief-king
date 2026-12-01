import { beforeEach, describe, expect, it, vi } from "vitest";
import { fireEvent, render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter, Route, Routes, useLocation } from "react-router-dom";
import Home from "./Home";

const m = vi.hoisted(() => ({
  user: null as { alias: string } | null,
  logout: vi.fn(),
  createGame: vi.fn(),
  getActiveLobby: vi.fn(),
  getLobby: vi.fn(),
  play: vi.fn(),
}));

vi.mock("../auth/useAuth", () => ({
  useAuth: () => ({ user: m.user, logout: m.logout }),
}));
vi.mock("../services/games", () => ({ createGame: m.createGame }));
vi.mock("../services/lobby", () => ({
  getActiveLobby: m.getActiveLobby,
  getLobby: m.getLobby,
}));
vi.mock("../hooks/useSoundEffect", () => ({
  useSoundEffect: () => ({ play: m.play }),
}));
vi.mock("../hooks/useBackgroundMusic", () => ({
  useBackgroundMusic: () => ({
    volume: 1,
    sfxVolume: 1,
    masterVolume: 1,
    isMuted: false,
    setVolume: vi.fn(),
    setSfxVolume: vi.fn(),
    setMasterVolume: vi.fn(),
    toggleMute: vi.fn(),
  }),
}));

function Location() {
  const loc = useLocation();
  return <div data-testid="location">{loc.pathname}</div>;
}

function renderHome() {
  return render(
    <MemoryRouter initialEntries={["/home"]}>
      <Routes>
        <Route path="*" element={<><Home /><Location /></>} />
      </Routes>
    </MemoryRouter>,
  );
}

const location = () => screen.getByTestId("location").textContent;

function modalByTitle(title: string) {
  return within(screen.getByRole("heading", { name: title }).closest(".modal-content") as HTMLElement);
}

describe("Home", () => {
  beforeEach(() => {
    vi.resetAllMocks();
    m.user = { alias: "ana" };
    m.getActiveLobby.mockRejectedValue({ status: 404 });
  });

  it("shows the user's alias and initial", () => {
    renderHome();
    expect(screen.getByText("ana")).toBeInTheDocument();
    expect(screen.getByText("A")).toBeInTheDocument();
  });

  it("shows placeholders when there is no user", () => {
    m.user = null;
    renderHome();
    expect(screen.getByText("Desconocido")).toBeInTheDocument();
    expect(screen.getByText("?")).toBeInTheDocument();
  });

  it("goes to the profile playing the profile sound", async () => {
    const user = userEvent.setup({ delay: null });
    renderHome();
    await user.click(screen.getByRole("button", { name: /Ladrón Activo/ }));
    expect(m.play).toHaveBeenCalledTimes(1);
    expect(location()).toBe("/profile");
  });

  it("goes to the public games list", async () => {
    const user = userEvent.setup({ delay: null });
    renderHome();
    await user.click(screen.getByRole("button", { name: "Buscar partida" }));
    expect(location()).toBe("/games/public");
  });

  describe("active game banner", () => {
    it("offers to return to an active lobby", async () => {
      const user = userEvent.setup({ delay: null });
      m.getActiveLobby.mockResolvedValue({ id: 4 });
      m.getLobby.mockResolvedValue({ id: 4, estado: "LOBBY" });
      renderHome();

      expect(await screen.findByText("Tienes una sala de espera activa")).toBeInTheDocument();
      expect(m.getLobby).toHaveBeenCalledWith(4);
      await user.click(screen.getByRole("button", { name: "Volver a la sala" }));
      expect(location()).toBe("/lobby/4");
    });

    it("offers to reconnect to a game in progress", async () => {
      const user = userEvent.setup({ delay: null });
      m.getActiveLobby.mockResolvedValue({ id: 8 });
      m.getLobby.mockResolvedValue({ id: 8, estado: "EN_CURSO" });
      renderHome();

      expect(await screen.findByText("Tienes una partida en curso")).toBeInTheDocument();
      await user.click(screen.getByRole("button", { name: "Reconectar" }));
      expect(location()).toBe("/game/8");
    });

    it("shows no banner for a finished game", async () => {
      m.getActiveLobby.mockResolvedValue({ id: 8 });
      const lobby = Promise.resolve({ id: 8, estado: "FINALIZADA" });
      m.getLobby.mockReturnValue(lobby);
      renderHome();
      await lobby;
      await Promise.resolve();
      expect(screen.queryByText(/Tienes una/)).not.toBeInTheDocument();
    });

    it("shows no banner when there is no active lobby", async () => {
      renderHome();
      await Promise.resolve();
      expect(m.getActiveLobby).toHaveBeenCalledTimes(1);
      expect(m.getLobby).not.toHaveBeenCalled();
      expect(screen.queryByText(/Tienes una/)).not.toBeInTheDocument();
    });
  });

  describe("create game", () => {
    it("creates a game with the default settings and goes to its lobby", async () => {
      const user = userEvent.setup({ delay: null });
      m.createGame.mockResolvedValue({ id: 12 });
      renderHome();

      await user.click(screen.getByRole("button", { name: "Crear Sala" }));
      const modal = modalByTitle("Organizar Golpe");
      expect(modal.getByText("Visible para todos los miembros del gremio.")).toBeInTheDocument();
      await user.click(modal.getByRole("button", { name: "Crear Sala" }));

      expect(m.createGame).toHaveBeenCalledWith({
        maxJugadores: 3,
        numRondas: 10,
        esPrivada: false,
        scoringMethod: "CLASSIC",
      });
      expect(m.play).toHaveBeenCalledTimes(1);
      await waitFor(() => expect(location()).toBe("/lobby/12"));
      expect(screen.queryByRole("heading", { name: "Organizar Golpe" })).not.toBeInTheDocument();
    });

    it("sends the chosen settings", async () => {
      const user = userEvent.setup({ delay: null });
      m.createGame.mockResolvedValue({ id: 3 });
      renderHome();

      await user.click(screen.getByRole("button", { name: "Crear Sala" }));
      const modal = modalByTitle("Organizar Golpe");
      const [players, rounds] = modal.getAllByRole("combobox");
      expect(within(rounds).getByRole("option", { name: "1 ronda" })).toBeInTheDocument();
      await user.selectOptions(players, "5");
      await user.selectOptions(rounds, "3");
      await user.click(modal.getByRole("button", { name: "Recuento del ladrón" }));
      await user.click(modal.getByRole("button", { name: "Privada" }));
      expect(modal.getByText("Solo visible para quien tenga la clave.")).toBeInTheDocument();
      await user.click(modal.getByRole("button", { name: "Crear Sala" }));

      expect(m.createGame).toHaveBeenCalledWith({
        maxJugadores: 5,
        numRondas: 3,
        esPrivada: true,
        scoringMethod: "THIEF_COUNT",
      });
    });

    it("shows the 'already in a room' message on 409", async () => {
      const user = userEvent.setup({ delay: null });
      vi.spyOn(console, "error").mockImplementation(() => {});
      m.createGame.mockRejectedValue({ status: 409 });
      renderHome();

      await user.click(screen.getByRole("button", { name: "Crear Sala" }));
      await user.click(modalByTitle("Organizar Golpe").getByRole("button", { name: "Crear Sala" }));

      expect(
        await screen.findByText(
          "Parece que ya estabas en una sala. Vuelve a entrar desde el listado de partidas o refresca.",
        ),
      ).toBeInTheDocument();
      expect(screen.getByRole("heading", { name: "¡Maldición!" })).toBeInTheDocument();
      expect(screen.queryByRole("heading", { name: "Organizar Golpe" })).not.toBeInTheDocument();
      expect(location()).toBe("/home");

      await user.click(screen.getByRole("button", { name: "Entendido" }));
      expect(screen.queryByRole("heading", { name: "¡Maldición!" })).not.toBeInTheDocument();
    });

    it("shows a generic error for other failures", async () => {
      const user = userEvent.setup({ delay: null });
      const consoleError = vi.spyOn(console, "error").mockImplementation(() => {});
      m.createGame.mockRejectedValue({ status: 500 });
      renderHome();

      await user.click(screen.getByRole("button", { name: "Crear Sala" }));
      await user.click(modalByTitle("Organizar Golpe").getByRole("button", { name: "Crear Sala" }));

      expect(await screen.findByText("No se pudo crear la sala. Inténtalo de nuevo.")).toBeInTheDocument();
      expect(consoleError).toHaveBeenCalled();
      expect(location()).toBe("/home");
    });

    it("shows a pending label while creating", async () => {
      const user = userEvent.setup({ delay: null });
      m.createGame.mockReturnValue(new Promise(() => {}));
      renderHome();

      await user.click(screen.getByRole("button", { name: "Crear Sala" }));
      await user.click(modalByTitle("Organizar Golpe").getByRole("button", { name: "Crear Sala" }));
      expect(modalByTitle("Organizar Golpe").getByRole("button", { name: "Creando..." })).toBeInTheDocument();
    });

    it("closes without creating on cancel", async () => {
      const user = userEvent.setup({ delay: null });
      renderHome();
      await user.click(screen.getByRole("button", { name: "Crear Sala" }));
      await user.click(modalByTitle("Organizar Golpe").getByRole("button", { name: "Cancelar" }));
      expect(screen.queryByRole("heading", { name: "Organizar Golpe" })).not.toBeInTheDocument();
      expect(m.createGame).not.toHaveBeenCalled();
    });
  });

  describe("logout", () => {
    it("logs out after confirmation and goes to login", async () => {
      const user = userEvent.setup({ delay: null });
      m.logout.mockResolvedValue(undefined);
      renderHome();

      await user.click(screen.getByTitle("Cerrar Sesión"));
      await user.click(modalByTitle("¿Abandonar la Taberna?").getByRole("button", { name: "Salir" }));

      expect(m.logout).toHaveBeenCalledTimes(1);
      await screen.findByText("/login");
      expect(location()).toBe("/login");
    });

    it("stays when the user cancels", async () => {
      const user = userEvent.setup({ delay: null });
      renderHome();
      await user.click(screen.getByTitle("Cerrar Sesión"));
      await user.click(screen.getByRole("button", { name: "Quedarse" }));
      expect(screen.queryByRole("heading", { name: "¿Abandonar la Taberna?" })).not.toBeInTheDocument();
      expect(m.logout).not.toHaveBeenCalled();
      expect(location()).toBe("/home");
    });
  });

  it("toggles sound settings and closes them with Escape", async () => {
    const user = userEvent.setup({ delay: null });
    renderHome();
    const toggle = screen.getByRole("button", { name: "Ajustes de sonido" });

    await user.click(toggle);
    expect(screen.getAllByRole("slider")).toHaveLength(3);
    fireEvent.keyDown(window, { key: "Escape" });
    expect(screen.queryAllByRole("slider")).toHaveLength(0);
  });
});
