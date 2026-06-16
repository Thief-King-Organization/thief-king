import { useEffect } from "react";
import { useBackgroundMusic } from "../hooks/useBackgroundMusic";

export default function BackgroundMusic() {
  const { currentTrack, volume, isMuted } = useBackgroundMusic();

  useEffect(() => {
    // BackgroundMusic is a silent lifecycle component.
    // Track switching is handled by MusicProvider's setTrack.
    // This component exists solely to survive route changes.
  }, [currentTrack, volume, isMuted]);

  return null;
}