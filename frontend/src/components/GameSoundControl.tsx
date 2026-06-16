import { useBackgroundMusic } from "../hooks/useBackgroundMusic";
import { VolumeIcon } from "../assets/VolumeIcon";
import { MuteIcon } from "../assets/MuteIcon";

export function GameSoundControl() {
  const { isMuted, masterVolume, toggleMute, setMasterVolume } = useBackgroundMusic();

  return (
    <div className="game-sound-control">
      <button
        className="game-sound-btn"
        onClick={toggleMute}
        title={isMuted ? "Activar sonido" : "Silenciar"}
        aria-label={isMuted ? "Activar sonido" : "Silenciar"}
      >
        {isMuted ? <MuteIcon /> : <VolumeIcon />}
      </button>
      <input
        type="range"
        min={0}
        max={1}
        step={0.01}
        value={masterVolume}
        onChange={(e) => setMasterVolume(Number(e.target.value))}
        className="game-sound-slider"
        aria-label="Volumen maestro"
      />
    </div>
  );
}
