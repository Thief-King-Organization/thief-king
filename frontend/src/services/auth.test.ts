import { describe, expect, it, vi } from "vitest";
import { changePassword, deleteAccount, getProfile, login, register, updateProfile } from "./auth";
import { apiFetch } from "./api";

vi.mock("./api", () => ({ apiFetch: vi.fn() }));

const apiFetchMock = vi.mocked(apiFetch);

describe("auth service", () => {
  it("register POSTs the request body and returns the profile", async () => {
    const profile = { id: 1, nombre: "A", apellidos: "B", email: "a@b.c", alias: "ab" };
    apiFetchMock.mockResolvedValue(profile);
    const req = { nombre: "A", apellidos: "B", email: "a@b.c", password: "pw", alias: "ab" };

    await expect(register(req)).resolves.toBe(profile);
    expect(apiFetchMock).toHaveBeenCalledWith("/api/auth/register", {
      method: "POST",
      body: JSON.stringify(req),
    });
  });

  it("login POSTs the credentials and returns the auth response", async () => {
    const res = { token: "t", user: { id: 1 } };
    apiFetchMock.mockResolvedValue(res);
    const req = { identificador: "ab", password: "pw" };

    await expect(login(req)).resolves.toBe(res);
    expect(apiFetchMock).toHaveBeenCalledWith("/api/auth/login", {
      method: "POST",
      body: JSON.stringify(req),
    });
  });

  it("getProfile GETs the profile", async () => {
    apiFetchMock.mockResolvedValue({ id: 1 });

    await expect(getProfile()).resolves.toEqual({ id: 1 });
    expect(apiFetchMock).toHaveBeenCalledWith("/api/player/profile");
  });

  it("updateProfile PUTs the changes", async () => {
    apiFetchMock.mockResolvedValue({ id: 1, alias: "new" });
    const req = { alias: "new" };

    await expect(updateProfile(req)).resolves.toEqual({ id: 1, alias: "new" });
    expect(apiFetchMock).toHaveBeenCalledWith("/api/player/profile", {
      method: "PUT",
      body: JSON.stringify(req),
    });
  });

  it("changePassword PUTs the passwords", async () => {
    apiFetchMock.mockResolvedValue(undefined);
    const req = { oldPassword: "a", newPassword: "b", confirmPassword: "b" };

    await expect(changePassword(req)).resolves.toBeUndefined();
    expect(apiFetchMock).toHaveBeenCalledWith("/api/player/password", {
      method: "PUT",
      body: JSON.stringify(req),
    });
  });

  it("deleteAccount sends DELETE", async () => {
    apiFetchMock.mockResolvedValue(undefined);

    await expect(deleteAccount()).resolves.toBeUndefined();
    expect(apiFetchMock).toHaveBeenCalledWith("/api/player", { method: "DELETE" });
  });

  it("propagates errors from apiFetch", async () => {
    const error = Object.assign(new Error("Bad credentials"), { status: 401 });
    apiFetchMock.mockRejectedValue(error);

    await expect(login({ identificador: "x", password: "y" })).rejects.toBe(error);
  });
});
