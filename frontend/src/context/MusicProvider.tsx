import React, { useCallback, useEffect, useRef, useState } from "react";
import { MusicContext, type MusicContextType, type TrackId } from "./MusicContext";
import {
  TRACKS,
  DEFAULT_VOLUME,
  CROSSFADE_MS,
  DUCK_LEVEL,
  MIN_DUCK_MS,
  DEFAULT_SFX_VOLUME,
  LS_SFX_VOLUME_KEY,
  DEFAULT_MASTER_VOLUME,
  LS_MASTER_VOLUME_KEY,
} from "../constants/sounds";

const LS_VOLUME_KEY = "tk_music_volume";

function loadVolume(): number {
  try {
    const stored = localStorage.getItem(LS_VOLUME_KEY);
    if (stored !== null) {
      const parsed = Number(stored);
      if (!Number.isNaN(parsed) && parsed >= 0 && parsed <= 1) {
        return parsed;
      }
    }
  } catch {
    // localStorage unavailable
  }
  return DEFAULT_VOLUME;
}

function saveVolume(v: number) {
  try {
    localStorage.setItem(LS_VOLUME_KEY, String(v));
  } catch {
    // localStorage unavailable
  }
}

function loadSfxVolume(): number {
  try {
    const stored = localStorage.getItem(LS_SFX_VOLUME_KEY);
    if (stored !== null) {
      const parsed = Number(stored);
      if (!Number.isNaN(parsed) && parsed >= 0 && parsed <= 1) {
        return parsed;
      }
    }
  } catch {
    // localStorage unavailable
  }
  return DEFAULT_SFX_VOLUME;
}

function saveSfxVolume(v: number) {
  try {
    localStorage.setItem(LS_SFX_VOLUME_KEY, String(v));
  } catch {
    // localStorage unavailable
  }
}

function loadMasterVolume(): number {
  try {
    const stored = localStorage.getItem(LS_MASTER_VOLUME_KEY);
    if (stored !== null) {
      const parsed = Number(stored);
      if (!Number.isNaN(parsed) && parsed >= 0 && parsed <= 1) {
        return parsed;
      }
    }
  } catch {
    // localStorage unavailable
  }
  return DEFAULT_MASTER_VOLUME;
}

function saveMasterVolume(v: number) {
  try {
    localStorage.setItem(LS_MASTER_VOLUME_KEY, String(v));
  } catch {
    // localStorage unavailable
  }
}

export function MusicProvider({ children }: Readonly<{ children: React.ReactNode }>) {
  const [currentTrack, setCurrentTrack] = useState<TrackId>("menu");
  const [volume, setVolumeState] = useState<number>(() => loadVolume());
  const [sfxVolume, setSfxVolumeState] = useState<number>(() => loadSfxVolume());
  const [masterVolume, setMasterVolumeState] = useState<number>(() => loadMasterVolume());
  const [isMuted, setIsMuted] = useState(false);

  const audioRefBattle = useRef<HTMLAudioElement | null>(null);
  const audioRefPiano = useRef<HTMLAudioElement | null>(null);
  const rafId = useRef<number | null>(null);
  const duckUntil = useRef<number>(0);
  const duckCount = useRef(0);
  const hasInteracted = useRef(false);
  const isFirstPlay = useRef(true);

  // Refs that mirror state for use inside callbacks without recreating them
  const currentTrackRef = useRef<TrackId>(currentTrack);
  const volumeRef = useRef(volume);
  const isMutedRef = useRef(isMuted);
  const masterVolumeRef = useRef(masterVolume);

  // Initialize audio elements
  useEffect(() => {
    audioRefBattle.current = new Audio(TRACKS.BATTLE);
    audioRefBattle.current.loop = true;
    audioRefBattle.current.preload = "auto";
    audioRefBattle.current.volume = 0;

    audioRefPiano.current = new Audio(TRACKS.PIANO);
    audioRefPiano.current.loop = true;
    audioRefPiano.current.preload = "auto";
    audioRefPiano.current.volume = isMuted ? 0 : masterVolume * volume;

    return () => {
      if (rafId.current !== null) {
        cancelAnimationFrame(rafId.current);
        rafId.current = null;
      }
      audioRefBattle.current?.pause();
      audioRefBattle.current = null;
      audioRefPiano.current?.pause();
      audioRefPiano.current = null;
    };
  }, []);

  // Keep refs in sync with state
  useEffect(() => { volumeRef.current = volume; }, [volume]);
  useEffect(() => { isMutedRef.current = isMuted; }, [isMuted]);
  useEffect(() => { masterVolumeRef.current = masterVolume; }, [masterVolume]);

  // Autoplay gate
  useEffect(() => {
    if (hasInteracted.current) return;

    const handleFirstInteraction = () => {
      if (hasInteracted.current) return;
      hasInteracted.current = true;

      const piano = audioRefPiano.current;
      if (piano) {
        piano.volume = isMuted ? 0 : masterVolume * volume;
        piano.play().catch(() => {
          // Autoplay blocked before interaction — silent fallback
        });
        isFirstPlay.current = false;
      }

      document.removeEventListener("click", handleFirstInteraction);
      document.removeEventListener("keydown", handleFirstInteraction);
    };

    document.addEventListener("click", handleFirstInteraction);
    document.addEventListener("keydown", handleFirstInteraction);

    return () => {
      document.removeEventListener("click", handleFirstInteraction);
      document.removeEventListener("keydown", handleFirstInteraction);
    };
  }, [volume, isMuted, masterVolume]);

  const crossFade = useCallback(
    (outRef: React.RefObject<HTMLAudioElement | null>, inRef: React.RefObject<HTMLAudioElement | null>) => {
      if (rafId.current !== null) {
        cancelAnimationFrame(rafId.current);
        rafId.current = null;

        // Pause the track that was being faded out — the rAF cancel leaves it playing
        const abandoned = currentTrackRef.current === "battle" ? audioRefBattle.current : audioRefPiano.current;
        if (abandoned) {
          abandoned.pause();
          abandoned.volume = 0;
        }
      }

      const out = outRef.current;
      const incoming = inRef.current;

      if (!out || !incoming) return;

      // First play — no fade, stop outgoing, start incoming
      if (isFirstPlay.current) {
        out.pause();
        out.volume = 0;
        incoming.volume = isMutedRef.current ? 0 : masterVolumeRef.current * volumeRef.current;
        incoming.play().catch(() => {});
        isFirstPlay.current = false;
        return;
      }

      // Ensure incoming track is playing before cross-fading
      incoming.play().catch(() => {});

      const startTime = performance.now();
      const duration = CROSSFADE_MS;
      const outStart = out.volume;

      function step(now: number) {
        const elapsed = now - startTime;
        const t = Math.min(elapsed / duration, 1);

        const safeOut = out!;
        const safeIn = incoming!;

        safeOut.volume = Math.max(0, outStart * (1 - t));
        safeIn.volume = (isMutedRef.current ? 0 : masterVolumeRef.current * volumeRef.current) * t;

        if (t < 1) {
          rafId.current = requestAnimationFrame(step);
        } else {
          safeOut.volume = 0;
          safeOut.pause();
          safeIn.volume = isMutedRef.current ? 0 : masterVolumeRef.current * volumeRef.current;
          rafId.current = null;
        }
      }

      rafId.current = requestAnimationFrame(step);
    },
    []  // stable — reads state via refs to avoid recreating on volume/mute changes
  );

  const setTrack = useCallback(
    (track: TrackId) => {
      if (track === currentTrackRef.current) return;

      const battle = audioRefBattle.current;
      const piano = audioRefPiano.current;

      if (track === "battle") {
        if (piano && battle) crossFade({ current: piano } as React.RefObject<HTMLAudioElement>, { current: battle } as React.RefObject<HTMLAudioElement>);
      } else {
        if (battle && piano) crossFade({ current: battle } as React.RefObject<HTMLAudioElement>, { current: piano } as React.RefObject<HTMLAudioElement>);
      }

      setCurrentTrack(track);
      currentTrackRef.current = track;
    },
    []  // stable — crossFade is stable, currentTrack is read from ref
  );

  const setVolume = useCallback(
    (v: number) => {
      const clamped = Math.max(0, Math.min(1, v));
      setVolumeState(clamped);
      saveVolume(clamped);

      const current = currentTrack === "battle" ? audioRefBattle.current : audioRefPiano.current;
      if (current && Date.now() >= duckUntil.current) {
        current.volume = isMuted ? 0 : masterVolume * clamped;
      }
    },
    [currentTrack, isMuted, masterVolume]
  );

  const setSfxVolume = useCallback(
    (v: number) => {
      const clamped = Math.max(0, Math.min(1, v));
      setSfxVolumeState(clamped);
      saveSfxVolume(clamped);
    },
    []
  );

  const setMasterVolume = useCallback(
    (v: number) => {
      const clamped = Math.max(0, Math.min(1, v));
      setMasterVolumeState(clamped);
      saveMasterVolume(clamped);

      const current = currentTrack === "battle" ? audioRefBattle.current : audioRefPiano.current;
      if (current && Date.now() >= duckUntil.current) {
        current.volume = isMuted ? 0 : clamped * volume;
      }
    },
    [currentTrack, isMuted, volume]
  );

  const toggleMute = useCallback(() => {
    setIsMuted((prev) => {
      const next = !prev;
      const current = currentTrack === "battle" ? audioRefBattle.current : audioRefPiano.current;
      if (current) {
        current.volume = next ? 0 : masterVolume * volume;
      }
      return next;
    });
  }, [currentTrack, volume, masterVolume]);

  const duck = useCallback(() => {
    const current = currentTrack === "battle" ? audioRefBattle.current : audioRefPiano.current;
    if (!current) return;

    duckCount.current += 1;
    duckUntil.current = Date.now() + MIN_DUCK_MS;
    current.volume = (isMuted ? 0 : masterVolume * volume) * DUCK_LEVEL;
  }, [currentTrack, isMuted, volume, masterVolume]);

  const restore = useCallback(() => {
    duckCount.current = Math.max(0, duckCount.current - 1);
    if (duckCount.current > 0) return; // Still have active ducks

    const current = currentTrack === "battle" ? audioRefBattle.current : audioRefPiano.current;
    if (current) {
      current.volume = isMuted ? 0 : masterVolume * volume;
    }
  }, [currentTrack, isMuted, volume, masterVolume]);

  const value: MusicContextType = {
    currentTrack,
    volume,
    sfxVolume,
    masterVolume,
    isMuted,
    setTrack,
    setVolume,
    setSfxVolume,
    setMasterVolume,
    toggleMute,
    duck,
    restore,
  };

  return <MusicContext.Provider value={value}>{children}</MusicContext.Provider>;
}