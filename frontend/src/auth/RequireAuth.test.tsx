import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter, Route, Routes, useLocation, useNavigate } from "react-router-dom";
import { describe, expect, it, vi } from "vitest";
import RequireAuth from "./RequireAuth";
import { AuthProvider } from "./AuthProvider";
import { LS_TOKEN } from "./authStorage";

vi.mock("../services/auth", () => ({ login: vi.fn() }));
vi.mock("../services/lobby", () => ({ getActiveLobby: vi.fn(), leaveLobby: vi.fn() }));

function LoginPage() {
  const location = useLocation();
  const navigate = useNavigate();
  const from = (location.state as { from?: string } | null)?.from ?? "none";
  return (
    <>
      <p>login page (from: {from})</p>
      <button onClick={() => navigate(-1)}>back</button>
    </>
  );
}

function renderAt(path: string) {
  return render(
    <AuthProvider>
      <MemoryRouter initialEntries={["/start", path]} initialIndex={1}>
        <Routes>
          <Route path="/login" element={<LoginPage />} />
          <Route path="/start" element={<p>start page</p>} />
          <Route element={<RequireAuth />}>
            <Route path="/profile" element={<p>profile page</p>} />
          </Route>
        </Routes>
      </MemoryRouter>
    </AuthProvider>,
  );
}

describe("RequireAuth", () => {
  it("renders the protected route when authenticated", () => {
    localStorage.setItem(LS_TOKEN, "tok");
    renderAt("/profile");

    expect(screen.getByText("profile page")).toBeInTheDocument();
    expect(screen.queryByText(/login page/)).not.toBeInTheDocument();
  });

  it("redirects to /login with the original path when not authenticated", () => {
    renderAt("/profile");

    expect(screen.getByText("login page (from: /profile)")).toBeInTheDocument();
    expect(screen.queryByText("profile page")).not.toBeInTheDocument();
  });

  it("replaces the protected entry so going back skips it", async () => {
    renderAt("/profile");

    await userEvent.click(screen.getByRole("button", { name: "back" }));

    expect(screen.getByText("start page")).toBeInTheDocument();
  });
});
