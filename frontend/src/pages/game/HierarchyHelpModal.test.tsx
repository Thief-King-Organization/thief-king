import { describe, expect, it, vi } from "vitest";
import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { HierarchyHelpModal } from "./HierarchyHelpModal";

describe("HierarchyHelpModal", () => {
  it("renders nothing when closed", () => {
    const { container } = render(<HierarchyHelpModal isOpen={false} onClose={vi.fn()} />);
    expect(container).toBeEmptyDOMElement();
  });

  it("shows the hierarchy sections when open", () => {
    render(<HierarchyHelpModal isOpen onClose={vi.fn()} />);
    expect(screen.getByRole("heading", { name: "Jerarquía de Cartas" })).toBeInTheDocument();
    expect(screen.getByRole("heading", { name: "Resolución Normal" })).toBeInTheDocument();
    expect(screen.getByRole("heading", { name: "Excepciones" })).toBeInTheDocument();
    expect(screen.getByRole("heading", { name: "Efectos Especiales" })).toBeInTheDocument();
    expect(screen.getAllByText("gana a")).toHaveLength(3);
    expect(screen.getByText("POLICÍA")).toBeInTheDocument();
  });

  it("closes from the close button and the overlay, not from inside the dialog", async () => {
    const user = userEvent.setup({ delay: null });
    const onClose = vi.fn();
    render(<HierarchyHelpModal isOpen onClose={onClose} />);

    await user.click(screen.getByRole("heading", { name: "Jerarquía de Cartas" }));
    expect(onClose).not.toHaveBeenCalled();

    await user.click(screen.getByRole("button", { name: "Cerrar" }));
    expect(onClose).toHaveBeenCalledTimes(1);

    const overlay = screen.getByRole("heading", { name: "Jerarquía de Cartas" }).closest(
      ".hierarchy-help-overlay",
    ) as HTMLElement;
    await user.click(overlay);
    expect(onClose).toHaveBeenCalledTimes(2);
  });
});
