import { act, renderHook } from "@testing-library/react";
import type React from "react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { useProfile } from "./useProfile";
import { useAuth } from "../auth/useAuth";
import type { AuthContextValue } from "../auth/AuthContext";
import {
  changePassword,
  deleteAccount,
  updateProfile,
  type ProfileResponse,
} from "../services/auth";

vi.mock("../auth/useAuth", () => ({ useAuth: vi.fn() }));
vi.mock("../services/auth", () => ({
  updateProfile: vi.fn(),
  changePassword: vi.fn(),
  deleteAccount: vi.fn(),
}));

const useAuthMock = vi.mocked(useAuth);
const updateProfileMock = vi.mocked(updateProfile);
const changePasswordMock = vi.mocked(changePassword);
const deleteAccountMock = vi.mocked(deleteAccount);

const USER: ProfileResponse = {
  id: 1,
  nombre: "Ana",
  apellidos: "López",
  email: "ana@example.com",
  alias: "ladrona",
};

let auth: { updateUser: ReturnType<typeof vi.fn>; logout: ReturnType<typeof vi.fn> };

function mockAuth(user: ProfileResponse | null) {
  auth = { updateUser: vi.fn(), logout: vi.fn().mockResolvedValue(undefined) };
  useAuthMock.mockReturnValue({
    token: user ? "t" : null,
    user,
    isAuthenticated: !!user,
    login: vi.fn(),
    logout: auth.logout,
    updateUser: auth.updateUser,
  } as AuthContextValue);
}

function formEvent() {
  return { preventDefault: vi.fn() } as unknown as React.FormEvent & { preventDefault: ReturnType<typeof vi.fn> };
}

describe("useProfile", () => {
  beforeEach(() => {
    vi.useFakeTimers();
    updateProfileMock.mockReset();
    changePasswordMock.mockReset();
    deleteAccountMock.mockReset();
    mockAuth(USER);
  });

  afterEach(() => {
    vi.useRealTimers();
  });

  it("initialises in VIEW mode with the profile form filled from the user", () => {
    const { result } = renderHook(() => useProfile());

    expect(result.current.user).toEqual(USER);
    expect(result.current.mode).toBe("VIEW");
    expect(result.current.loading).toBe(false);
    expect(result.current.msg).toBeNull();
    expect(result.current.fieldErrors).toEqual({});
    expect(result.current.showDeleteWarning).toBe(false);
    expect(result.current.showEmailWarning).toBe(false);
    expect(result.current.profileForm).toEqual({
      nombre: "Ana",
      apellidos: "López",
      email: "ana@example.com",
      alias: "ladrona",
    });
    expect(result.current.passForm).toEqual({ oldPassword: "", newPassword: "", confirmPassword: "" });
  });

  it("keeps an empty form and reports no changes without a user", () => {
    mockAuth(null);
    const { result } = renderHook(() => useProfile());

    expect(result.current.profileForm).toEqual({ nombre: "", apellidos: "", email: "", alias: "" });
    act(() => result.current.setMode("EDIT"));
    act(() => result.current.setProfileForm({ nombre: "X", apellidos: "", email: "", alias: "" }));
    expect(result.current.hasChanges).toBe(false);
  });

  describe("hasChanges", () => {
    it("is false in VIEW mode even with edited fields", () => {
      const { result } = renderHook(() => useProfile());
      act(() => result.current.setProfileForm({ ...result.current.profileForm, nombre: "Otro" }));
      expect(result.current.hasChanges).toBe(false);
    });

    it.each(["nombre", "apellidos", "email", "alias"] as const)(
      "is true in EDIT mode when %s differs from the user",
      (field) => {
        const { result } = renderHook(() => useProfile());
        act(() => result.current.setMode("EDIT"));
        expect(result.current.hasChanges).toBe(false);

        act(() => result.current.setProfileForm({ ...result.current.profileForm, [field]: "changed" }));
        expect(result.current.hasChanges).toBe(true);
      },
    );

    it.each(["oldPassword", "newPassword", "confirmPassword"] as const)(
      "is true in PASSWORD mode when %s is non-empty",
      (field) => {
        const { result } = renderHook(() => useProfile());
        act(() => result.current.setMode("PASSWORD"));
        expect(result.current.hasChanges).toBe(false);

        act(() => result.current.setPassForm({ ...result.current.passForm, [field]: "x" }));
        expect(result.current.hasChanges).toBe(true);
      },
    );
  });

  describe("handleUpdate / executeUpdate", () => {
    it("asks for confirmation instead of updating when the email changed", async () => {
      const { result } = renderHook(() => useProfile());
      act(() => result.current.setProfileForm({ ...result.current.profileForm, email: "new@example.com" }));
      const e = formEvent();

      await act(async () => result.current.handleUpdate(e));

      expect(e.preventDefault).toHaveBeenCalledTimes(1);
      expect(result.current.showEmailWarning).toBe(true);
      expect(updateProfileMock).not.toHaveBeenCalled();
      expect(result.current.loading).toBe(false);
    });

    it("updates the user, shows a success toast that hides and clears, then returns to VIEW", async () => {
      const updated = { ...USER, nombre: "Ana María" };
      updateProfileMock.mockResolvedValueOnce(updated);
      const { result } = renderHook(() => useProfile());
      act(() => result.current.setMode("EDIT"));
      act(() => result.current.setProfileForm({ ...result.current.profileForm, nombre: "Ana María" }));
      const e = formEvent();

      await act(async () => result.current.handleUpdate(e));

      expect(e.preventDefault).toHaveBeenCalled();
      expect(updateProfileMock).toHaveBeenCalledWith({
        nombre: "Ana María",
        apellidos: "López",
        email: "ana@example.com",
        alias: "ladrona",
      });
      expect(auth.updateUser).toHaveBeenCalledWith(updated);
      expect(result.current.loading).toBe(false);
      expect(result.current.msg).toEqual({ type: "success", text: "Datos actualizados en el gremio.", hide: false });
      expect(result.current.mode).toBe("EDIT");

      act(() => vi.advanceTimersByTime(1499));
      expect(result.current.mode).toBe("EDIT");
      act(() => vi.advanceTimersByTime(1));
      expect(result.current.mode).toBe("VIEW");

      act(() => vi.advanceTimersByTime(299));
      expect(result.current.msg?.hide).toBe(false);
      act(() => vi.advanceTimersByTime(1));
      expect(result.current.msg).toEqual({ type: "success", text: "Datos actualizados en el gremio.", hide: true });

      act(() => vi.advanceTimersByTime(400));
      expect(result.current.msg).toBeNull();
    });

    it("executeUpdate (confirmed email change) hides the warning and dispatches auth:logout instead of updateUser", async () => {
      updateProfileMock.mockResolvedValueOnce({ ...USER, email: "new@example.com" });
      const listener = vi.fn();
      globalThis.addEventListener("auth:logout", listener);
      const { result } = renderHook(() => useProfile());
      act(() => result.current.setShowEmailWarning(true));

      await act(async () => result.current.executeUpdate());

      globalThis.removeEventListener("auth:logout", listener);
      expect(listener).toHaveBeenCalledTimes(1);
      expect(auth.updateUser).not.toHaveBeenCalled();
      expect(result.current.showEmailWarning).toBe(false);
      expect(result.current.msg).toBeNull();
      expect(result.current.loading).toBe(false);
    });

    it("reports loading while the update request is in flight", async () => {
      let resolve!: (u: ProfileResponse) => void;
      updateProfileMock.mockReturnValueOnce(new Promise((res) => (resolve = res)));
      const { result } = renderHook(() => useProfile());

      let pending!: Promise<void>;
      act(() => {
        pending = result.current.executeUpdate();
      });
      expect(result.current.loading).toBe(true);

      await act(async () => {
        resolve(USER);
        await pending;
      });
      expect(result.current.loading).toBe(false);
    });

    it("shows field errors and the API message on failure", async () => {
      updateProfileMock.mockRejectedValueOnce({ message: "Alias en uso", errors: { alias: "Ya existe" } });
      const { result } = renderHook(() => useProfile());

      await act(async () => result.current.handleUpdate(formEvent()));

      expect(result.current.fieldErrors).toEqual({ alias: "Ya existe" });
      expect(result.current.msg).toEqual({ type: "error", text: "Alias en uso", hide: false });
      expect(result.current.loading).toBe(false);
      expect(auth.updateUser).not.toHaveBeenCalled();
    });

    it("falls back to a generic message and leaves field errors empty without details", async () => {
      updateProfileMock.mockRejectedValueOnce({});
      const { result } = renderHook(() => useProfile());

      await act(async () => result.current.handleUpdate(formEvent()));

      expect(result.current.fieldErrors).toEqual({});
      expect(result.current.msg).toEqual({ type: "error", text: "Error al actualizar.", hide: false });
    });

    it("clears previous field errors on a new submit", async () => {
      updateProfileMock.mockRejectedValueOnce({ errors: { alias: "bad" } });
      const { result } = renderHook(() => useProfile());
      await act(async () => result.current.handleUpdate(formEvent()));
      expect(result.current.fieldErrors).toEqual({ alias: "bad" });

      updateProfileMock.mockResolvedValueOnce(USER);
      await act(async () => result.current.handleUpdate(formEvent()));
      expect(result.current.fieldErrors).toEqual({});
    });
  });

  describe("handleChangePass", () => {
    it("rejects mismatched new passwords without calling the API", async () => {
      const { result } = renderHook(() => useProfile());
      act(() => result.current.setPassForm({ oldPassword: "a", newPassword: "b", confirmPassword: "c" }));

      await act(async () => result.current.handleChangePass());

      expect(changePasswordMock).not.toHaveBeenCalled();
      expect(result.current.msg).toEqual({ type: "error", text: "Las nuevas claves no coinciden.", hide: false });
      expect(result.current.loading).toBe(false);
      expect(result.current.passForm).toEqual({ oldPassword: "a", newPassword: "b", confirmPassword: "c" });
    });

    it("changes the password, resets the form, toasts success and returns to VIEW after 1.5s", async () => {
      changePasswordMock.mockResolvedValueOnce(undefined);
      const { result } = renderHook(() => useProfile());
      act(() => result.current.setMode("PASSWORD"));
      act(() => result.current.setPassForm({ oldPassword: "a", newPassword: "b", confirmPassword: "b" }));

      await act(async () => result.current.handleChangePass());

      expect(changePasswordMock).toHaveBeenCalledWith({ oldPassword: "a", newPassword: "b", confirmPassword: "b" });
      expect(result.current.passForm).toEqual({ oldPassword: "", newPassword: "", confirmPassword: "" });
      expect(result.current.msg).toEqual({ type: "success", text: "Cifrado de seguridad renovado.", hide: false });
      expect(result.current.loading).toBe(false);
      expect(result.current.mode).toBe("PASSWORD");

      act(() => vi.advanceTimersByTime(1500));
      expect(result.current.mode).toBe("VIEW");
    });

    it("shows field errors and the API message on failure, keeping the form", async () => {
      changePasswordMock.mockRejectedValueOnce({ message: "Clave incorrecta", errors: { oldPassword: "mal" } });
      const { result } = renderHook(() => useProfile());
      act(() => result.current.setPassForm({ oldPassword: "a", newPassword: "b", confirmPassword: "b" }));

      await act(async () => result.current.handleChangePass());

      expect(result.current.fieldErrors).toEqual({ oldPassword: "mal" });
      expect(result.current.msg).toEqual({ type: "error", text: "Clave incorrecta", hide: false });
      expect(result.current.passForm).toEqual({ oldPassword: "a", newPassword: "b", confirmPassword: "b" });
      expect(result.current.loading).toBe(false);
    });

    it("falls back to a generic message", async () => {
      changePasswordMock.mockRejectedValueOnce({});
      const { result } = renderHook(() => useProfile());

      await act(async () => result.current.handleChangePass());

      expect(result.current.msg).toEqual({ type: "error", text: "Error al cambiar clave.", hide: false });
    });
  });

  describe("handleDeleteAccount", () => {
    it("deletes, toasts success, logs out and closes the warning", async () => {
      deleteAccountMock.mockResolvedValueOnce(undefined);
      const { result } = renderHook(() => useProfile());
      act(() => result.current.setShowDeleteWarning(true));

      await act(async () => result.current.handleDeleteAccount());

      expect(deleteAccountMock).toHaveBeenCalledTimes(1);
      expect(auth.logout).toHaveBeenCalledTimes(1);
      expect(result.current.msg).toEqual({ type: "success", text: "Cuenta eliminada con éxito.", hide: false });
      expect(result.current.showDeleteWarning).toBe(false);
      expect(result.current.loading).toBe(false);
    });

    it.each([
      [{ message: "No se puede" }, "No se puede"],
      [{}, "Error al eliminar la cuenta."],
    ])("on failure %j shows %s, does not log out and closes the warning", async (err, text) => {
      deleteAccountMock.mockRejectedValueOnce(err);
      const { result } = renderHook(() => useProfile());
      act(() => result.current.setShowDeleteWarning(true));

      await act(async () => result.current.handleDeleteAccount());

      expect(auth.logout).not.toHaveBeenCalled();
      expect(result.current.msg).toEqual({ type: "error", text, hide: false });
      expect(result.current.showDeleteWarning).toBe(false);
      expect(result.current.loading).toBe(false);
    });
  });
});
