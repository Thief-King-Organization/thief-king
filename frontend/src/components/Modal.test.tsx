import { describe, expect, it, vi } from "vitest";
import { fireEvent, render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { Modal } from "./Modal";

function renderModal(props: Partial<React.ComponentProps<typeof Modal>> = {}) {
  const onConfirm = vi.fn();
  const onCancel = vi.fn();
  const utils = render(
    <Modal isOpen title="Título" onConfirm={onConfirm} onCancel={onCancel} {...props}>
      <p>Contenido del modal</p>
    </Modal>,
  );
  return { ...utils, onConfirm, onCancel };
}

describe("Modal", () => {
  it("renders nothing when closed", () => {
    const { container } = renderModal({ isOpen: false });
    expect(container).toBeEmptyDOMElement();
    expect(screen.queryByText("Contenido del modal")).not.toBeInTheDocument();
  });

  it("shows title, children and the default button texts when open", () => {
    renderModal();
    expect(screen.getByRole("heading", { name: "Título" })).toBeInTheDocument();
    expect(screen.getByText("Contenido del modal")).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Aceptar" })).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Cancelar" })).toBeInTheDocument();
  });

  it("calls onConfirm and onCancel from their buttons with custom texts", async () => {
    const user = userEvent.setup({ delay: null });
    const { onConfirm, onCancel } = renderModal({ confirmText: "Sí", cancelText: "No" });

    await user.click(screen.getByRole("button", { name: "Sí" }));
    expect(onConfirm).toHaveBeenCalledTimes(1);
    expect(onCancel).not.toHaveBeenCalled();

    await user.click(screen.getByRole("button", { name: "No" }));
    expect(onCancel).toHaveBeenCalledTimes(1);
    expect(onConfirm).toHaveBeenCalledTimes(1);
  });

  it("hides the cancel button when cancelText is empty", () => {
    renderModal({ cancelText: "" });
    expect(screen.getAllByRole("button").map((b) => b.textContent)).not.toContain("Cancelar");
    expect(screen.getByRole("button", { name: "Aceptar" })).toBeInTheDocument();
  });

  it("cancels when the backdrop is clicked", async () => {
    const user = userEvent.setup({ delay: null });
    const { onCancel, onConfirm } = renderModal();
    await user.click(screen.getByLabelText("Cerrar modal al hacer clic en el fondo"));
    expect(onCancel).toHaveBeenCalledTimes(1);
    expect(onConfirm).not.toHaveBeenCalled();
  });

  it("cancels on Escape only while open", () => {
    const { onCancel, rerender, onConfirm } = renderModal();

    fireEvent.keyDown(globalThis.window, { key: "Enter" });
    expect(onCancel).not.toHaveBeenCalled();

    fireEvent.keyDown(globalThis.window, { key: "Escape" });
    expect(onCancel).toHaveBeenCalledTimes(1);

    rerender(
      <Modal isOpen={false} title="Título" onConfirm={onConfirm} onCancel={onCancel}>
        <p>Contenido del modal</p>
      </Modal>,
    );
    fireEvent.keyDown(globalThis.window, { key: "Escape" });
    expect(onCancel).toHaveBeenCalledTimes(1);
  });
});
