import { beforeEach, describe, expect, it, vi } from "vitest";
import { fireEvent, render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter, Route, Routes } from "react-router-dom";
import Login from "./Login";

const auth = vi.hoisted(() => ({ login: vi.fn() }));

vi.mock("../auth/useAuth", () => ({
  useAuth: () => ({ login: auth.login }),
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

function renderLogin() {
  return render(
    <MemoryRouter initialEntries={["/login"]}>
      <Routes>
        <Route path="/login" element={<Login />} />
        <Route path="/home" element={<div>HOME PAGE</div>} />
        <Route path="/register" element={<div>REGISTER PAGE</div>} />
      </Routes>
    </MemoryRouter>,
  );
}

async function fillAndSubmit(user: ReturnType<typeof userEvent.setup>) {
  await user.type(screen.getByPlaceholderText("Email o Alias del Ladrón"), "ana@x.com");
  await user.type(screen.getByPlaceholderText("Contraseña Secreta"), "Secreta1!");
  await user.click(screen.getByRole("button", { name: "Iniciar Sesión" }));
}

describe("Login", () => {
  beforeEach(() => {
    vi.resetAllMocks();
  });

  it("logs in with the form values and navigates home", async () => {
    const user = userEvent.setup({ delay: null });
    auth.login.mockResolvedValue(undefined);
    renderLogin();

    await fillAndSubmit(user);

    expect(auth.login).toHaveBeenCalledTimes(1);
    expect(auth.login).toHaveBeenCalledWith({ identificador: "ana@x.com", password: "Secreta1!" });
    expect(await screen.findByText("HOME PAGE")).toBeInTheDocument();
  });

  it("disables the submit button while the login is pending", async () => {
    const user = userEvent.setup({ delay: null });
    let resolve!: () => void;
    auth.login.mockReturnValue(new Promise<void>((r) => (resolve = r)));
    renderLogin();

    await fillAndSubmit(user);

    const pending = screen.getByRole("button", { name: "Iniciando sesión..." });
    expect(pending).toBeDisabled();

    resolve();
    expect(await screen.findByText("HOME PAGE")).toBeInTheDocument();
  });

  it.each([
    ["the first field error", { errors: { identificador: "Usuario no encontrado", password: "x" } }, "Usuario no encontrado"],
    ["the API message", { status: 401, message: "Credenciales inválidas" }, "Credenciales inválidas"],
    ["a generic message for an object without details", { status: 500 }, "Error al iniciar sesión."],
    ["a generic message for a non-object error", "boom", "Error al iniciar sesión."],
  ])("shows %s when login fails", async (_label, error, expected) => {
    const user = userEvent.setup({ delay: null });
    auth.login.mockRejectedValue(error);
    renderLogin();

    await fillAndSubmit(user);

    expect(await screen.findByText(expected)).toBeInTheDocument();
    expect(screen.queryByText("HOME PAGE")).not.toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Iniciar Sesión" })).toBeEnabled();
  });

  it("clears the previous error when submitting again", async () => {
    const user = userEvent.setup({ delay: null });
    auth.login.mockRejectedValueOnce({ message: "Credenciales inválidas" });
    let resolve!: () => void;
    auth.login.mockReturnValueOnce(new Promise<void>((r) => (resolve = r)));
    renderLogin();

    await fillAndSubmit(user);
    expect(await screen.findByText("Credenciales inválidas")).toBeInTheDocument();

    await user.click(screen.getByRole("button", { name: "Iniciar Sesión" }));
    expect(screen.queryByText("Credenciales inválidas")).not.toBeInTheDocument();
    resolve();
    expect(await screen.findByText("HOME PAGE")).toBeInTheDocument();
  });

  it("navigates to the register page", async () => {
    const user = userEvent.setup({ delay: null });
    renderLogin();
    await user.click(screen.getByRole("button", { name: "Regístrate" }));
    expect(screen.getByText("REGISTER PAGE")).toBeInTheDocument();
    expect(auth.login).not.toHaveBeenCalled();
  });

  it("toggles the sound settings panel and closes it with Escape", async () => {
    const user = userEvent.setup({ delay: null });
    renderLogin();
    expect(screen.queryAllByRole("slider")).toHaveLength(0);

    const toggle = screen.getByRole("button", { name: "Ajustes de sonido" });
    await user.click(toggle);
    expect(screen.getAllByRole("slider")).toHaveLength(3);

    await user.click(toggle);
    expect(screen.queryAllByRole("slider")).toHaveLength(0);

    await user.click(toggle);
    fireEvent.keyDown(window, { key: "Escape" });
    expect(screen.queryAllByRole("slider")).toHaveLength(0);
  });
});
