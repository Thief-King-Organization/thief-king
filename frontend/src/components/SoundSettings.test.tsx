import { beforeEach, describe, expect, it, vi } from "vitest";
import { fireEvent, render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { SoundSettings } from "./SoundSettings";

const music = vi.hoisted(() => ({
  state: {
    volume: 0.4,
    sfxVolume: 0.6,
    masterVolume: 0.8,
    isMuted: false,
  },
  setVolume: vi.fn(),
  setSfxVolume: vi.fn(),
  setMasterVolume: vi.fn(),
  toggleMute: vi.fn(),
}));

vi.mock("../hooks/useBackgroundMusic", () => ({
  useBackgroundMusic: () => ({
    ...music.state,
    setVolume: music.setVolume,
    setSfxVolume: music.setSfxVolume,
    setMasterVolume: music.setMasterVolume,
    toggleMute: music.toggleMute,
  }),
}));

describe("SoundSettings", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    music.state = { volume: 0.4, sfxVolume: 0.6, masterVolume: 0.8, isMuted: false };
  });

  it("shows master, music and effects sliders with the current values", () => {
    render(<SoundSettings />);
    expect(screen.getByText("General")).toBeInTheDocument();
    expect(screen.getByText("Música")).toBeInTheDocument();
    expect(screen.getByText("Efectos")).toBeInTheDocument();

    const [master, musicSlider, sfx] = screen.getAllByRole("slider");
    expect(master).toHaveValue("0.8");
    expect(musicSlider).toHaveValue("0.4");
    expect(sfx).toHaveValue("0.6");
  });

  it("sends numeric values to the matching setter", () => {
    render(<SoundSettings />);
    const [master, musicSlider, sfx] = screen.getAllByRole("slider");

    fireEvent.change(master, { target: { value: "0.25" } });
    expect(music.setMasterVolume).toHaveBeenCalledWith(0.25);

    fireEvent.change(musicSlider, { target: { value: "0.1" } });
    expect(music.setVolume).toHaveBeenCalledWith(0.1);

    fireEvent.change(sfx, { target: { value: "1" } });
    expect(music.setSfxVolume).toHaveBeenCalledWith(1);

    expect(music.setMasterVolume).toHaveBeenCalledTimes(1);
    expect(music.setVolume).toHaveBeenCalledTimes(1);
    expect(music.setSfxVolume).toHaveBeenCalledTimes(1);
  });

  it("shows the unmuted state and toggles mute", async () => {
    const user = userEvent.setup({ delay: null });
    render(<SoundSettings />);
    const btn = screen.getByTitle("Silenciar");
    expect(btn).toHaveTextContent("🔊");
    await user.click(btn);
    expect(music.toggleMute).toHaveBeenCalledTimes(1);
  });

  it("shows the muted state", () => {
    music.state.isMuted = true;
    render(<SoundSettings />);
    expect(screen.getByTitle("Activar sonido")).toHaveTextContent("🔇");
  });
});
