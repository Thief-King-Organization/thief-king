import { useBackgroundMusic } from "../hooks/useBackgroundMusic";

export function SoundSettings() {
  const { volume, sfxVolume, masterVolume, setVolume, setSfxVolume, setMasterVolume, isMuted, toggleMute } =
    useBackgroundMusic();

  return (
    <div className="sound-settings">
      <div className="sound-settings-row">
        <label className="sound-settings-label">General</label>
        <input
          type="range"
          min={0}
          max={1}
          step={0.01}
          value={masterVolume}
          onChange={(e) => setMasterVolume(Number(e.target.value))}
          className="sound-settings-slider"
        />
      </div>
      <div className="sound-settings-row">
        <label className="sound-settings-label">Música</label>
        <input
          type="range"
          min={0}
          max={1}
          step={0.01}
          value={volume}
          onChange={(e) => setVolume(Number(e.target.value))}
          className="sound-settings-slider"
        />
      </div>
      <div className="sound-settings-row">
        <label className="sound-settings-label">Efectos</label>
        <input
          type="range"
          min={0}
          max={1}
          step={0.01}
          value={sfxVolume}
          onChange={(e) => setSfxVolume(Number(e.target.value))}
          className="sound-settings-slider"
        />
      </div>
      <button
        className="sound-settings-mute-btn"
        onClick={toggleMute}
        type="button"
        title={isMuted ? "Activar sonido" : "Silenciar"}
      >
        {isMuted ? "🔇" : "🔊"}
      </button>
    </div>
  );
}
