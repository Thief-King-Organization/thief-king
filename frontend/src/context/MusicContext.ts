import { createContext } from "react";

export type TrackId = 'menu' | 'battle';

export type MusicContextType = {
  currentTrack: TrackId;
  volume: number;
  sfxVolume: number;
  masterVolume: number;
  isMuted: boolean;
  setTrack: (track: TrackId) => void;
  setVolume: (v: number) => void;
  setSfxVolume: (v: number) => void;
  setMasterVolume: (v: number) => void;
  toggleMute: () => void;
  duck: () => void;
  restore: () => void;
};

export const MusicContext = createContext<MusicContextType | undefined>(undefined);