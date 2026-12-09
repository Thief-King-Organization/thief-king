import { describe, expect, it } from "vitest";
import { render, screen } from "@testing-library/react";
import AuthCardLayout from "./AuthCardLayout";

describe("AuthCardLayout", () => {
  it("renders the brand, the given title and its children", () => {
    render(
      <AuthCardLayout title="Acceso">
        <button type="button">Hijo</button>
      </AuthCardLayout>,
    );
    expect(screen.getByRole("heading", { level: 1, name: "Thief King" })).toBeInTheDocument();
    expect(screen.getByRole("heading", { level: 2, name: "Acceso" })).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Hijo" })).toBeInTheDocument();
  });
});
