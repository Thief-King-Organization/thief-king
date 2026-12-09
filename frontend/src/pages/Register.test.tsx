import { beforeEach, describe, expect, it, vi } from "vitest";
import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter, Route, Routes } from "react-router-dom";
import Register from "./Register";

const services = vi.hoisted(() => ({ register: vi.fn() }));

vi.mock("../services/auth", () => ({
  register: services.register,
}));

function renderRegister() {
  return render(
    <MemoryRouter initialEntries={["/register"]}>
      <Routes>
        <Route path="/register" element={<Register />} />
        <Route path="/login" element={<div>LOGIN PAGE</div>} />
      </Routes>
    </MemoryRouter>,
  );
}

async function fillForm(
  user: ReturnType<typeof userEvent.setup>,
  { password = "Secreta1!", confirm = "Secreta1!" } = {},
) {
  await user.type(screen.getByPlaceholderText("Nombre"), "Ana");
  await user.type(screen.getByPlaceholderText("Apellidos"), "García");
  await user.type(screen.getByPlaceholderText("Alias (Tu nombre clave)"), "ana");
  await user.type(screen.getByPlaceholderText("Correo Electrónico"), "ana@x.com");
  await user.type(screen.getByPlaceholderText("Contraseña"), password);
  await user.type(screen.getByPlaceholderText("Repetir Contraseña"), confirm);
}

describe("Register", () => {
  beforeEach(() => {
    vi.resetAllMocks();
  });

  it("rejects mismatched passwords without calling the API", async () => {
    const user = userEvent.setup({ delay: null });
    renderRegister();

    await fillForm(user, { confirm: "Distinta1!" });
    await user.click(screen.getByRole("button", { name: "Unirse al Gremio" }));

    expect(screen.getByText("Las contraseñas no coinciden.")).toBeInTheDocument();
    expect(services.register).not.toHaveBeenCalled();
    expect(screen.getByRole("button", { name: "Unirse al Gremio" })).toBeEnabled();
  });

  it("registers with the form data (without the confirmation) and goes to login", async () => {
    const user = userEvent.setup({ delay: null });
    services.register.mockResolvedValue({ id: 1 });
    renderRegister();

    await fillForm(user);
    await user.click(screen.getByRole("button", { name: "Unirse al Gremio" }));

    expect(services.register).toHaveBeenCalledTimes(1);
    expect(services.register).toHaveBeenCalledWith({
      nombre: "Ana",
      apellidos: "García",
      email: "ana@x.com",
      password: "Secreta1!",
      alias: "ana",
    });
    expect(await screen.findByText("LOGIN PAGE")).toBeInTheDocument();
  });

  it("shows a pending state while registering", async () => {
    const user = userEvent.setup({ delay: null });
    let resolve!: () => void;
    services.register.mockReturnValue(new Promise<void>((r) => (resolve = r)));
    renderRegister();

    await fillForm(user);
    await user.click(screen.getByRole("button", { name: "Unirse al Gremio" }));

    expect(screen.getByRole("button", { name: "Firmando..." })).toBeDisabled();
    resolve();
    expect(await screen.findByText("LOGIN PAGE")).toBeInTheDocument();
  });

  it.each([
    ["the first field error", { errors: { email: "Email ya registrado", alias: "x" } }, "Email ya registrado"],
    ["the API message", { message: "Alias en uso" }, "Alias en uso"],
    ["a generic message for an object without details", { status: 500 }, "Error al crear la cuenta."],
    ["a generic message for a non-object error", null, "Error al crear la cuenta."],
  ])("shows %s when registration fails", async (_label, error, expected) => {
    const user = userEvent.setup({ delay: null });
    services.register.mockRejectedValue(error);
    renderRegister();

    await fillForm(user);
    await user.click(screen.getByRole("button", { name: "Unirse al Gremio" }));

    expect(await screen.findByText(expected)).toBeInTheDocument();
    expect(screen.queryByText("LOGIN PAGE")).not.toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Unirse al Gremio" })).toBeEnabled();
  });

  it("clears a previous error on the next submit", async () => {
    const user = userEvent.setup({ delay: null });
    renderRegister();

    await fillForm(user, { confirm: "Distinta1!" });
    await user.click(screen.getByRole("button", { name: "Unirse al Gremio" }));
    expect(screen.getByText("Las contraseñas no coinciden.")).toBeInTheDocument();

    services.register.mockResolvedValue({ id: 1 });
    await user.clear(screen.getByPlaceholderText("Repetir Contraseña"));
    await user.type(screen.getByPlaceholderText("Repetir Contraseña"), "Secreta1!");
    await user.click(screen.getByRole("button", { name: "Unirse al Gremio" }));

    expect(screen.queryByText("Las contraseñas no coinciden.")).not.toBeInTheDocument();
    expect(await screen.findByText("LOGIN PAGE")).toBeInTheDocument();
  });

  it("navigates to login from the switch link", async () => {
    const user = userEvent.setup({ delay: null });
    renderRegister();
    await user.click(screen.getByRole("button", { name: "Entrar" }));
    expect(screen.getByText("LOGIN PAGE")).toBeInTheDocument();
    expect(services.register).not.toHaveBeenCalled();
  });
});
