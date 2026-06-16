import { useContext } from "react";
import { MusicContext } from "../context/MusicContext";

export function useBackgroundMusic() {
  const ctx = useContext(MusicContext);
  if (ctx === undefined) {
    throw new Error("useBackgroundMusic must be used within a MusicProvider");
  }
  return ctx;
}