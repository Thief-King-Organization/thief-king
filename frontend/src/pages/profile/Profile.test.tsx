import { beforeEach, describe, expect, it, vi } from "vitest";
import { fireEvent, render, screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter, Route, Routes, useLocation } from "react-router-dom";
import Profile from "./Profile";
import type { ProfileMode } from "../../hooks/useProfile";
import type { ChangePasswordRequest, ProfileResponse, UpdateProfileRequest } from "../../services/auth";

type ProfileHook = {
  user: ProfileResponse | null;
  mode: ProfileMode;
  loading: boolean;
  msg: { type: "success" | "error"; text: string; hide?: boolean } | null;
  fieldErrors: Record<string, string>;
  profileForm: UpdateProfileRequest;
  passForm: ChangePasswordRequest;
  showEmailWarning: boolean;
  showDeleteWarning: boolean;
  hasChanges: boolean;
};

const m = vi.hoisted(() => ({
  hook: {} as ProfileHook,
  setMode: vi.fn(),
  setProfileForm: vi.fn(),
  setPassForm: vi.fn(),
  handleUpdate: vi.fn(),
  handleChangePass: vi.fn(),
  setShowEmailWarning: vi.fn(),
  handleDeleteAccount: vi.fn(),
  setShowDeleteWarning: vi.fn(),
  executeUpdate: vi.fn(),
}));

vi.mock("../../hooks/useProfile", () => ({
  useProfile: () => ({
    ...m.hook,
    setMode: m.setMode,
    setProfileForm: m.setProfileForm,
    setPassForm: m.setPassForm,
    handleUpdate: m.handleUpdate,
    handleChangePass: m.handleChangePass,
    setShowEmailWarning: m.setShowEmailWarning,
    handleDeleteAccount: m.handleDeleteAccount,
    setShowDeleteWarning: m.setShowDeleteWarning,
    executeUpdate: m.executeUpdate,
  }),
}));

function Location() {
  return <div data-testid="location">{useLocation().pathname}</div>;
}

function renderProfile() {
  return render(
    <MemoryRouter initialEntries={["/profile"]}>
      <Routes>
        <Route path="*" element={<><Profile /><Location /></>} />
      </Routes>
    </MemoryRouter>,
  );
}

const location = () => screen.getByTestId("location").textContent;

const user: ProfileResponse = { id: 1, nombre: "Ana", apellidos: "García", email: "ana@x.com", alias: "ana" };

function modalByTitle(title: string) {
  return within(screen.getByRole("heading", { name: title }).closest(".modal-content") as HTMLElement);
}

describe("Profile", () => {
  beforeEach(() => {
    vi.resetAllMocks();
    m.hook = {
      user,
      mode: "VIEW",
      loading: false,
      msg: null,
      fieldErrors: {},
      profileForm: { nombre: "Ana", apellidos: "García", email: "ana@x.com", alias: "ana" },
      passForm: { oldPassword: "", newPassword: "", confirmPassword: "" },
      showEmailWarning: false,
      showDeleteWarning: false,
      hasChanges: false,
    };
  });

  describe("view mode", () => {
    it("shows the user's data and rank", () => {
      renderProfile();
      expect(screen.getByRole("heading", { name: "ana" })).toBeInTheDocument();
      expect(screen.getByText("a")).toBeInTheDocument();
      expect(screen.getByText("Ladrón Novato")).toBeInTheDocument();
      expect(screen.getByText("Ana García")).toBeInTheDocument();
      expect(screen.getByText("ana@x.com")).toBeInTheDocument();
    });

    it("shows a default avatar letter without a user", () => {
      m.hook.user = null;
      renderProfile();
      expect(screen.getByText("T")).toBeInTheDocument();
    });

    it("switches to edit and security modes and asks to delete the account", async () => {
      const u = userEvent.setup({ delay: null });
      renderProfile();
      await u.click(screen.getByRole("button", { name: "✎ Editar datos" }));
      expect(m.setMode).toHaveBeenCalledWith("EDIT");
      await u.click(screen.getByRole("button", { name: "🛡 Seguridad" }));
      expect(m.setMode).toHaveBeenCalledWith("PASSWORD");
      await u.click(screen.getByRole("button", { name: "☠ Eliminar cuenta" }));
      expect(m.setShowDeleteWarning).toHaveBeenCalledWith(true);
    });

    it("navigates to history, stats and home", async () => {
      const u = userEvent.setup({ delay: null });
      renderProfile();
      await u.click(screen.getByRole("button", { name: /Historial/ }));
      expect(location()).toBe("/player/games/history");
      await u.click(screen.getByRole("button", { name: /Estadísticas/ }));
      expect(location()).toBe("/player/stats");
      await u.click(screen.getByRole("button", { name: "← VOLVER A LA GUARIDA" }));
      expect(location()).toBe("/home");
    });

    it("shows the status message", () => {
      m.hook.msg = { type: "success", text: "Datos actualizados en el gremio." };
      renderProfile();
      expect(screen.getByText("Datos actualizados en el gremio.")).toBeInTheDocument();
    });
  });

  describe("edit mode", () => {
    beforeEach(() => {
      m.hook.mode = "EDIT";
    });

    it("prefills the form and merges each change into it", () => {
      const { container } = renderProfile();
      expect(screen.getByText("Modificando Registro")).toBeInTheDocument();
      const inputs = Array.from(container.querySelectorAll("input.guild-input")) as HTMLInputElement[];
      expect(inputs.map((i) => i.value)).toEqual(["ana", "Ana", "García", "ana@x.com"]);

      fireEvent.change(inputs[0], { target: { value: "anita" } });
      expect(m.setProfileForm).toHaveBeenLastCalledWith({ ...m.hook.profileForm, alias: "anita" });
      fireEvent.change(inputs[1], { target: { value: "Ana M" } });
      expect(m.setProfileForm).toHaveBeenLastCalledWith({ ...m.hook.profileForm, nombre: "Ana M" });
      fireEvent.change(inputs[2], { target: { value: "López" } });
      expect(m.setProfileForm).toHaveBeenLastCalledWith({ ...m.hook.profileForm, apellidos: "López" });
      fireEvent.change(inputs[3], { target: { value: "new@x.com" } });
      expect(m.setProfileForm).toHaveBeenLastCalledWith({ ...m.hook.profileForm, email: "new@x.com" });
    });

    it("shows field errors", () => {
      m.hook.fieldErrors = { alias: "Alias en uso", nombre: "Nombre requerido", email: "Email inválido" };
      renderProfile();
      expect(screen.getByText("Alias en uso")).toBeInTheDocument();
      expect(screen.getByText("Nombre requerido")).toBeInTheDocument();
      expect(screen.getByText("Email inválido")).toBeInTheDocument();
    });

    it("disables confirm without changes", () => {
      renderProfile();
      expect(screen.getByRole("button", { name: "Confirmar cambios" })).toBeDisabled();
    });

    it("confirms the update when there are changes", async () => {
      const u = userEvent.setup({ delay: null });
      m.hook.hasChanges = true;
      renderProfile();
      await u.click(screen.getByRole("button", { name: "Confirmar cambios" }));
      expect(m.handleUpdate).toHaveBeenCalledTimes(1);
      expect(m.handleChangePass).not.toHaveBeenCalled();
    });

    it("shows a saving state", () => {
      m.hook = { ...m.hook, hasChanges: true, loading: true };
      renderProfile();
      expect(screen.getByRole("button", { name: "Guardando..." })).toBeDisabled();
    });

    it("cancels back to view mode", async () => {
      const u = userEvent.setup({ delay: null });
      renderProfile();
      await u.click(screen.getByRole("button", { name: "Cancelar" }));
      expect(m.setMode).toHaveBeenCalledWith("VIEW");
    });
  });

  describe("password mode", () => {
    beforeEach(() => {
      m.hook.mode = "PASSWORD";
      m.hook.passForm = { oldPassword: "old", newPassword: "new", confirmPassword: "new" };
    });

    it("shows the password form, rules and merges each change", () => {
      const { container } = renderProfile();
      expect(screen.getByText("Protocolo de Seguridad")).toBeInTheDocument();
      expect(screen.getByText("Mínimo 8 caracteres.")).toBeInTheDocument();

      const inputs = Array.from(container.querySelectorAll("input.guild-input")) as HTMLInputElement[];
      expect(inputs.map((i) => i.value)).toEqual(["old", "new", "new"]);
      inputs.forEach((i) => expect(i).toHaveAttribute("type", "password"));

      fireEvent.change(inputs[0], { target: { value: "old2" } });
      expect(m.setPassForm).toHaveBeenLastCalledWith({ ...m.hook.passForm, oldPassword: "old2" });
      fireEvent.change(inputs[1], { target: { value: "new2" } });
      expect(m.setPassForm).toHaveBeenLastCalledWith({ ...m.hook.passForm, newPassword: "new2" });
      fireEvent.change(inputs[2], { target: { value: "new3" } });
      expect(m.setPassForm).toHaveBeenLastCalledWith({ ...m.hook.passForm, confirmPassword: "new3" });
    });

    it("toggles password visibility", async () => {
      const u = userEvent.setup({ delay: null });
      const { container } = renderProfile();
      await u.click(screen.getByRole("button", { name: "Mostrar claves" }));
      container.querySelectorAll("input.guild-input").forEach((i) => expect(i).toHaveAttribute("type", "text"));
      await u.click(screen.getByRole("button", { name: "Ocultar claves" }));
      container.querySelectorAll("input.guild-input").forEach((i) => expect(i).toHaveAttribute("type", "password"));
    });

    it("shows the new password error", () => {
      m.hook.fieldErrors = { newPassword: "Clave débil" };
      renderProfile();
      expect(screen.getByText("Clave débil")).toBeInTheDocument();
    });

    it("confirms the password change", async () => {
      const u = userEvent.setup({ delay: null });
      m.hook.hasChanges = true;
      renderProfile();
      await u.click(screen.getByRole("button", { name: "Confirmar cambios" }));
      expect(m.handleChangePass).toHaveBeenCalledTimes(1);
      expect(m.handleUpdate).not.toHaveBeenCalled();
    });
  });

  describe("warnings", () => {
    it("confirms or cancels the email change warning", async () => {
      const u = userEvent.setup({ delay: null });
      m.hook.showEmailWarning = true;
      renderProfile();
      const modal = modalByTitle("¡Alto ahí!");
      await u.click(modal.getByRole("button", { name: "Sí, cambiar y salir" }));
      expect(m.executeUpdate).toHaveBeenCalledTimes(1);
      await u.click(modal.getByRole("button", { name: "Mejor me quedo" }));
      expect(m.setShowEmailWarning).toHaveBeenCalledWith(false);
    });

    it("confirms or cancels the account deletion warning", async () => {
      const u = userEvent.setup({ delay: null });
      m.hook.showDeleteWarning = true;
      renderProfile();
      const modal = modalByTitle("¡Última advertencia!");
      await u.click(modal.getByRole("button", { name: "Sí, eliminar mi cuenta" }));
      expect(m.handleDeleteAccount).toHaveBeenCalledTimes(1);
      await u.click(modal.getByRole("button", { name: "Mejor me quedo" }));
      expect(m.setShowDeleteWarning).toHaveBeenCalledWith(false);
    });

    it("hides both warnings by default", () => {
      renderProfile();
      expect(screen.queryByRole("heading", { name: "¡Alto ahí!" })).not.toBeInTheDocument();
      expect(screen.queryByRole("heading", { name: "¡Última advertencia!" })).not.toBeInTheDocument();
    });
  });
});
