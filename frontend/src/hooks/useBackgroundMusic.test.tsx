import { renderHook } from "@testing-library/react";
import type React from "react";
import { describe, expect, it, vi } from "vitest";
import { useBackgroundMusic } from "./useBackgroundMusic";
import { MusicContext, type MusicContextType } from "../context/MusicContext";

describe("useBackgroundMusic", () => {
  it("returns the MusicContext value from the nearest provider", () => {
    const value = { currentTrack: "battle", volume: 0.4 } as MusicContextType;
    const wrapper = ({ children }: { children: React.ReactNode }) => (
      <MusicContext.Provider value={value}>{children}</MusicContext.Provider>
    );

    const { result } = renderHook(() => useBackgroundMusic(), { wrapper });

    expect(result.current).toBe(value);
  });

  it("throws outside a MusicProvider", () => {
    vi.spyOn(console, "error").mockImplementation(() => {});

    expect(() => renderHook(() => useBackgroundMusic())).toThrow(
      "useBackgroundMusic must be used within a MusicProvider",
    );
  });
});
