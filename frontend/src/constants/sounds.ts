export const TRACKS = {
  BATTLE: '/sounds/battle_music.wav',
  PIANO: '/sounds/piano_music.mp3',
} as const;

export const DEFAULT_VOLUME = 0.5;
export const CROSSFADE_MS = 400;
export const DUCK_LEVEL = 0.2;
export const MIN_DUCK_MS = 300;

export const SFX = {
  CREATE_GAME: "/sounds/effects/create_game_2.mp3",
  PLAY_CARD: "/sounds/effects/play_card.mp3",
  VIEW_PROFILE: "/sounds/effects/view_profile.wav",
  TURN_NOTIFICATION: "/sounds/effects/turn.mp3",
} as const;

export const SFX_VOLUME: Record<keyof typeof SFX, number> = {
  CREATE_GAME: 0.3,
  PLAY_CARD: 0.25,
  VIEW_PROFILE: 0.3,
  TURN_NOTIFICATION: 0.35,
};

export const DEFAULT_SFX_VOLUME = 0.7;
export const LS_SFX_VOLUME_KEY = "tk_sfx_volume";

export const DEFAULT_MASTER_VOLUME = 1;
export const LS_MASTER_VOLUME_KEY = "tk_master_volume";