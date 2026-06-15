import { createContext } from "react";

export type TrackId = 'menu' | 'battle';

export type MusicContextType = {
  currentTrack: TrackId;
  volume: number;
  sfxVolume: number;
  isMuted: boolean;
  setTrack: (track: TrackId) => void;
  setVolume: (v: number) => void;
  setSfxVolume: (v: number) => void;
  toggleMute: () => void;
  duck: () => void;
  restore: () => void;
};

export const MusicContext = createContext<MusicContextType | undefined>(undefined);