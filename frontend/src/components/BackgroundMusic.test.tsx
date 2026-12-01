import { describe, expect, it, vi } from "vitest";
import { render } from "@testing-library/react";
import BackgroundMusic from "./BackgroundMusic";

const music = vi.hoisted(() => ({ useBackgroundMusic: vi.fn() }));

vi.mock("../hooks/useBackgroundMusic", () => ({
  useBackgroundMusic: music.useBackgroundMusic,
}));

describe("BackgroundMusic", () => {
  it("subscribes to the music context and renders nothing", () => {
    music.useBackgroundMusic.mockReturnValue({ currentTrack: "menu", volume: 1, isMuted: false });
    const { container } = render(<BackgroundMusic />);
    expect(container).toBeEmptyDOMElement();
    expect(music.useBackgroundMusic).toHaveBeenCalled();
  });
});
