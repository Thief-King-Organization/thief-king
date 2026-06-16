import { useCallback, useEffect, useRef } from "react";
import { useBackgroundMusic } from "./useBackgroundMusic";

interface UseSoundEffectOptions {
  src: string;
  volume: number;
  duck?: boolean;
  suppressPlayErrors?: boolean;
}

export function useSoundEffect({ src, volume, duck = true, suppressPlayErrors = false }: UseSoundEffectOptions) {
  const { sfxVolume, masterVolume, isMuted, duck: duckMusic, restore } = useBackgroundMusic();
  const audioRef = useRef<HTMLAudioElement | null>(null);
  const isDuckedRef = useRef(false);

  const play = useCallback(() => {
    if (audioRef.current) {
      audioRef.current.pause();
      audioRef.current = null;
    }

    if (duck) {
      duckMusic();
      isDuckedRef.current = true;
    }

    const audio = new Audio(src);
    audio.volume = isMuted ? 0 : masterVolume * sfxVolume * volume;
    audioRef.current = audio;

    audio.onended = () => {
      if (audioRef.current !== audio) return;
      audioRef.current = null;
      if (isDuckedRef.current) {
        restore();
        isDuckedRef.current = false;
      }
    };

    audio.play().catch((error) => {
      if (audioRef.current !== audio) return;
      if (!(suppressPlayErrors && error instanceof DOMException && error.name === "NotAllowedError")) {
        console.error("Failed to play sound effect:", error);
      }
      audioRef.current = null;
      if (isDuckedRef.current) {
        restore();
        isDuckedRef.current = false;
      }
    });
  }, [src, volume, duck, suppressPlayErrors, sfxVolume, masterVolume, isMuted, duckMusic, restore]);

  useEffect(() => {
    return () => {
      if (audioRef.current) {
        // Don't kill audio that's currently playing — let it finish
        if (!audioRef.current.paused) {
          return;
        }
        audioRef.current.pause();
        audioRef.current.currentTime = 0;
        audioRef.current = null;
        if (isDuckedRef.current) {
          restore();
          isDuckedRef.current = false;
        }
      }
    };
  }, [restore]);

  return { play };
}
