import { beforeEach, describe, expect, it, vi } from "vitest";
import { fireEvent, render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { GameSoundControl } from "./GameSoundControl";

const music = vi.hoisted(() => ({
  state: { isMuted: false, masterVolume: 0.5 },
  toggleMute: vi.fn(),
  setMasterVolume: vi.fn(),
}));

vi.mock("../hooks/useBackgroundMusic", () => ({
  useBackgroundMusic: () => ({
    ...music.state,
    toggleMute: music.toggleMute,
    setMasterVolume: music.setMasterVolume,
  }),
}));

describe("GameSoundControl", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    music.state = { isMuted: false, masterVolume: 0.5 };
  });

  it("offers to mute when sound is on and toggles mute", async () => {
    const user = userEvent.setup({ delay: null });
    render(<GameSoundControl />);
    const btn = screen.getByRole("button", { name: "Silenciar" });
    expect(btn).toHaveAttribute("title", "Silenciar");
    await user.click(btn);
    expect(music.toggleMute).toHaveBeenCalledTimes(1);
  });

  it("offers to unmute when muted", () => {
    music.state.isMuted = true;
    render(<GameSoundControl />);
    expect(screen.getByRole("button", { name: "Activar sonido" })).toHaveAttribute(
      "title",
      "Activar sonido",
    );
  });

  it("shows the master volume and updates it as a number", () => {
    render(<GameSoundControl />);
    const slider = screen.getByRole("slider", { name: "Volumen maestro" });
    expect(slider).toHaveValue("0.5");

    fireEvent.change(slider, { target: { value: "0.75" } });
    expect(music.setMasterVolume).toHaveBeenCalledTimes(1);
    expect(music.setMasterVolume).toHaveBeenCalledWith(0.75);
  });
});
