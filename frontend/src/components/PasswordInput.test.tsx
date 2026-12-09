import { describe, expect, it, vi } from "vitest";
import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { useState } from "react";
import { PasswordInput } from "./PasswordInput";

function Controlled({ onValue }: { onValue: (v: string) => void }) {
  const [value, setValue] = useState("");
  return (
    <PasswordInput
      id="pwd"
      name="pwd"
      autoComplete="new-password"
      className="custom"
      placeholder="Contraseña"
      value={value}
      onChange={(e) => {
        setValue(e.target.value);
        onValue(e.target.value);
      }}
    />
  );
}

describe("PasswordInput", () => {
  it("renders a password field with the given attributes", () => {
    render(<Controlled onValue={vi.fn()} />);
    const input = screen.getByPlaceholderText("Contraseña");
    expect(input).toHaveAttribute("type", "password");
    expect(input).toHaveAttribute("id", "pwd");
    expect(input).toHaveAttribute("name", "pwd");
    expect(input).toHaveAttribute("autocomplete", "new-password");
    expect(input).toHaveClass("custom");
  });

  it("forwards typed values to onChange", async () => {
    const user = userEvent.setup({ delay: null });
    const onValue = vi.fn();
    render(<Controlled onValue={onValue} />);

    await user.type(screen.getByPlaceholderText("Contraseña"), "ab");

    expect(onValue).toHaveBeenLastCalledWith("ab");
    expect(screen.getByPlaceholderText("Contraseña")).toHaveValue("ab");
  });

  it("toggles visibility and the accessible state of the toggle button", async () => {
    const user = userEvent.setup({ delay: null });
    render(<Controlled onValue={vi.fn()} />);
    const input = screen.getByPlaceholderText("Contraseña");

    const show = screen.getByRole("button", { name: "Mostrar contraseña" });
    expect(show).toHaveAttribute("aria-pressed", "false");
    expect(show).toHaveAttribute("type", "button");

    await user.click(show);
    expect(input).toHaveAttribute("type", "text");
    const hide = screen.getByRole("button", { name: "Ocultar contraseña" });
    expect(hide).toHaveAttribute("aria-pressed", "true");

    await user.click(hide);
    expect(input).toHaveAttribute("type", "password");
    expect(screen.getByRole("button", { name: "Mostrar contraseña" })).toBeInTheDocument();
  });
});
