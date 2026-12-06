import { beforeEach, describe, expect, it, vi } from "vitest";
import { render, screen } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import App from "./App";

const m = vi.hoisted(() => ({ isAuthenticated: false }));

vi.mock("./auth/useAuth", () => ({
  useAuth: () => ({ isAuthenticated: m.isAuthenticated }),
}));
vi.mock("./components/BackgroundMusic.tsx", () => ({ default: () => <div>MUSIC</div> }));
vi.mock("./pages/Home.tsx", () => ({ default: () => <div>HOME PAGE</div> }));
vi.mock("./pages/Login.tsx", () => ({ default: () => <div>LOGIN PAGE</div> }));
vi.mock("./pages/Register.tsx", () => ({ default: () => <div>REGISTER PAGE</div> }));
vi.mock("./pages/profile/Profile.tsx", () => ({ default: () => <div>PROFILE PAGE</div> }));
vi.mock("./pages/game/Lobby.tsx", () => ({ default: () => <div>LOBBY PAGE</div> }));
vi.mock("./pages/game/Game.tsx", () => ({ default: () => <div>GAME PAGE</div> }));
vi.mock("./pages/Games.tsx", () => ({ default: () => <div>GAMES PAGE</div> }));
vi.mock("./pages/game/ranking/GameRanking.tsx", () => ({ default: () => <div>RANKING PAGE</div> }));
vi.mock("./pages/history/History.tsx", () => ({ default: () => <div>HISTORY PAGE</div> }));
vi.mock("./pages/profile/PlayerStats.tsx", () => ({ default: () => <div>STATS PAGE</div> }));

function renderAt(path: string) {
  return render(
    <MemoryRouter initialEntries={[path]}>
      <App />
    </MemoryRouter>,
  );
}

const protectedRoutes: [string, string][] = [
  ["/home", "HOME PAGE"],
  ["/profile", "PROFILE PAGE"],
  ["/lobby/5", "LOBBY PAGE"],
  ["/games/public", "GAMES PAGE"],
  ["/game/5", "GAME PAGE"],
  ["/game/5/ranking", "RANKING PAGE"],
  ["/player/games/history", "HISTORY PAGE"],
  ["/player/stats", "STATS PAGE"],
];

describe("App routing", () => {
  beforeEach(() => {
    m.isAuthenticated = false;
  });

  it("always mounts the background music", () => {
    renderAt("/login");
    expect(screen.getByText("MUSIC")).toBeInTheDocument();
  });

  it("redirects the root path to login", () => {
    renderAt("/");
    expect(screen.getByText("LOGIN PAGE")).toBeInTheDocument();
  });

  it.each([
    ["/login", "LOGIN PAGE"],
    ["/register", "REGISTER PAGE"],
  ])("serves the public route %s", (path, page) => {
    renderAt(path);
    expect(screen.getByText(page)).toBeInTheDocument();
  });

  it.each(protectedRoutes)("redirects %s to login when not authenticated", (path, page) => {
    renderAt(path);
    expect(screen.getByText("LOGIN PAGE")).toBeInTheDocument();
    expect(screen.queryByText(page)).not.toBeInTheDocument();
  });

  it.each(protectedRoutes)("serves %s when authenticated", (path, page) => {
    m.isAuthenticated = true;
    renderAt(path);
    expect(screen.getByText(page)).toBeInTheDocument();
    expect(screen.queryByText("LOGIN PAGE")).not.toBeInTheDocument();
  });
});
