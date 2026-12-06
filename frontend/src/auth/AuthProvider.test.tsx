import { act, render, renderHook, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { AuthProvider } from "./AuthProvider";
import { useAuth } from "./useAuth";
import { LS_TOKEN, LS_USER } from "./authStorage";
import { login as apiLogin, type ProfileResponse } from "../services/auth";
import { getActiveLobby, leaveLobby } from "../services/lobby";

vi.mock("../services/auth", () => ({ login: vi.fn() }));
vi.mock("../services/lobby", () => ({ getActiveLobby: vi.fn(), leaveLobby: vi.fn() }));

const apiLoginMock = vi.mocked(apiLogin);
const getActiveLobbyMock = vi.mocked(getActiveLobby);
const leaveLobbyMock = vi.mocked(leaveLobby);

const ana: ProfileResponse = { id: 1, nombre: "Ana", apellidos: "Ruiz", email: "ana@x.es", alias: "ana" };
const bea: ProfileResponse = { id: 1, nombre: "Ana", apellidos: "Ruiz", email: "ana@x.es", alias: "bea" };

function Consumer() {
  const auth = useAuth();
  return (
    <div>
      <p data-testid="authenticated">{String(auth.isAuthenticated)}</p>
      <p data-testid="token">{auth.token ?? "none"}</p>
      <p data-testid="alias">{auth.user?.alias ?? "none"}</p>
      <button
        onClick={() => {
          auth.login({ identificador: "ana", password: "pw" }).catch((e: Error) => {
            document.title = `login failed: ${e.message}`;
          });
        }}
      >
        login
      </button>
      <button onClick={() => void auth.logout()}>logout</button>
      <button onClick={() => auth.updateUser(bea)}>update</button>
    </div>
  );
}

function renderWithProvider() {
  return render(
    <AuthProvider>
      <Consumer />
    </AuthProvider>,
  );
}

function expectLoggedOut() {
  expect(screen.getByTestId("authenticated")).toHaveTextContent("false");
  expect(screen.getByTestId("token")).toHaveTextContent("none");
  expect(screen.getByTestId("alias")).toHaveTextContent("none");
  expect(localStorage.getItem(LS_TOKEN)).toBeNull();
  expect(localStorage.getItem(LS_USER)).toBeNull();
}

function storeSession() {
  localStorage.setItem(LS_TOKEN, "tok");
  localStorage.setItem(LS_USER, JSON.stringify(ana));
}

beforeEach(() => {
  document.title = "";
  apiLoginMock.mockReset();
  getActiveLobbyMock.mockReset();
  leaveLobbyMock.mockReset();
});

describe("AuthProvider", () => {
  it("starts logged out when nothing is stored", () => {
    renderWithProvider();
    expectLoggedOut();
  });

  it("restores the token and user from localStorage", () => {
    storeSession();
    renderWithProvider();

    expect(screen.getByTestId("authenticated")).toHaveTextContent("true");
    expect(screen.getByTestId("token")).toHaveTextContent("tok");
    expect(screen.getByTestId("alias")).toHaveTextContent("ana");
  });

  it("drops a corrupt stored user but keeps the token", () => {
    localStorage.setItem(LS_TOKEN, "tok");
    localStorage.setItem(LS_USER, "{bad");
    renderWithProvider();

    expect(screen.getByTestId("authenticated")).toHaveTextContent("true");
    expect(screen.getByTestId("alias")).toHaveTextContent("none");
    expect(localStorage.getItem(LS_USER)).toBeNull();
  });

  it("login stores the session and exposes the user", async () => {
    apiLoginMock.mockResolvedValue({ token: "new-tok", user: ana });
    renderWithProvider();

    await userEvent.click(screen.getByRole("button", { name: "login" }));

    await waitFor(() => expect(screen.getByTestId("authenticated")).toHaveTextContent("true"));
    expect(apiLoginMock).toHaveBeenCalledWith({ identificador: "ana", password: "pw" });
    expect(screen.getByTestId("token")).toHaveTextContent("new-tok");
    expect(screen.getByTestId("alias")).toHaveTextContent("ana");
    expect(localStorage.getItem(LS_TOKEN)).toBe("new-tok");
    expect(JSON.parse(localStorage.getItem(LS_USER)!)).toEqual(ana);
  });

  it("login rejects and leaves the session untouched when the API fails", async () => {
    apiLoginMock.mockRejectedValue(new Error("Bad credentials"));
    renderWithProvider();

    await userEvent.click(screen.getByRole("button", { name: "login" }));

    await waitFor(() => expect(document.title).toBe("login failed: Bad credentials"));
    expectLoggedOut();
  });

  it("logout leaves the active lobby and clears the session", async () => {
    storeSession();
    getActiveLobbyMock.mockResolvedValue({ id: 42 });
    leaveLobbyMock.mockResolvedValue(undefined);
    renderWithProvider();

    await userEvent.click(screen.getByRole("button", { name: "logout" }));

    await waitFor(() => expect(screen.getByTestId("authenticated")).toHaveTextContent("false"));
    expect(getActiveLobbyMock).toHaveBeenCalledTimes(1);
    expect(leaveLobbyMock).toHaveBeenCalledWith(42);
    expectLoggedOut();
  });

  it("logout still clears the session when there is no active lobby", async () => {
    storeSession();
    getActiveLobbyMock.mockRejectedValue(Object.assign(new Error("HTTP 404"), { status: 404 }));
    renderWithProvider();

    await userEvent.click(screen.getByRole("button", { name: "logout" }));

    await waitFor(() => expect(screen.getByTestId("authenticated")).toHaveTextContent("false"));
    expect(leaveLobbyMock).not.toHaveBeenCalled();
    expectLoggedOut();
  });

  it("logout still clears the session when leaving the lobby fails", async () => {
    storeSession();
    getActiveLobbyMock.mockResolvedValue({ id: 42 });
    leaveLobbyMock.mockRejectedValue(new Error("HTTP 500"));
    renderWithProvider();

    await userEvent.click(screen.getByRole("button", { name: "logout" }));

    await waitFor(() => expect(screen.getByTestId("authenticated")).toHaveTextContent("false"));
    expectLoggedOut();
  });

  it("logout without a stored token does not call the lobby API", async () => {
    renderWithProvider();

    await userEvent.click(screen.getByRole("button", { name: "logout" }));

    expect(getActiveLobbyMock).not.toHaveBeenCalled();
    expect(leaveLobbyMock).not.toHaveBeenCalled();
    expectLoggedOut();
  });

  it("logs out when the auth:logout event is dispatched", async () => {
    storeSession();
    getActiveLobbyMock.mockResolvedValue({ id: 42 });
    leaveLobbyMock.mockResolvedValue(undefined);
    renderWithProvider();

    act(() => {
      globalThis.dispatchEvent(new Event("auth:logout"));
    });

    await waitFor(() => expect(screen.getByTestId("authenticated")).toHaveTextContent("false"));
    expect(leaveLobbyMock).toHaveBeenCalledWith(42);
    expectLoggedOut();
  });

  it("stops listening for auth:logout after unmount", () => {
    storeSession();
    const { unmount } = renderWithProvider();
    unmount();

    globalThis.dispatchEvent(new Event("auth:logout"));

    expect(getActiveLobbyMock).not.toHaveBeenCalled();
    expect(localStorage.getItem(LS_TOKEN)).toBe("tok");
  });

  it("updateUser stores and exposes the updated user", async () => {
    storeSession();
    renderWithProvider();

    await userEvent.click(screen.getByRole("button", { name: "update" }));

    expect(screen.getByTestId("alias")).toHaveTextContent("bea");
    expect(screen.getByTestId("token")).toHaveTextContent("tok");
    expect(JSON.parse(localStorage.getItem(LS_USER)!)).toEqual(bea);
  });
});

describe("useAuth", () => {
  it("throws when used outside <AuthProvider />", () => {
    vi.spyOn(console, "error").mockImplementation(() => {});
    expect(() => renderHook(() => useAuth())).toThrow("useAuth must be used within <AuthProvider />");
  });

  it("returns the context value inside <AuthProvider />", () => {
    storeSession();
    const { result } = renderHook(() => useAuth(), { wrapper: AuthProvider });

    expect(result.current.isAuthenticated).toBe(true);
    expect(result.current.token).toBe("tok");
    expect(result.current.user).toEqual(ana);
  });
});
