import { useEffect, useRef, useState } from "react";
import type { PlayerTableStateDTO } from "../../services/game";
import { useSoundEffect } from "../useSoundEffect";
import { SFX, SFX_VOLUME } from "../../constants/sounds";

type UseTurnBannerParams = {
  activePlayer: PlayerTableStateDTO | null;
  isGameplayPhase: boolean;
  turnKey: string | null;
};

export function useTurnBanner({
  activePlayer,
  isGameplayPhase,
  turnKey,
}: UseTurnBannerParams) {
  const [bannerPlayer, setBannerPlayer] = useState<PlayerTableStateDTO | null>(null);

  const lastShownTurnKeyRef = useRef<string | null>(null);
  const timeoutRef = useRef<number | null>(null);

  const { play: playTurnNotification } = useSoundEffect({
    src: SFX.TURN_NOTIFICATION,
    volume: SFX_VOLUME.TURN_NOTIFICATION,
    suppressPlayErrors: true,
  });

  useEffect(() => {
    // Synchronises banner display with game-phase/turn-key signals from WebSocket.
    // setState is the intended output of this synchronisation effect, not a side-effect.
    /* eslint-disable react-hooks/set-state-in-effect */
    if (!isGameplayPhase) {
      lastShownTurnKeyRef.current = null;
      setBannerPlayer(null);

      if (timeoutRef.current !== null) {
        window.clearTimeout(timeoutRef.current);
        timeoutRef.current = null;
      }

      return;
    }

    if (!activePlayer || !turnKey) {
      return;
    }

    if (lastShownTurnKeyRef.current === turnKey) {
      return;
    }

    lastShownTurnKeyRef.current = turnKey;

    if (activePlayer.esYo) {
      playTurnNotification();
    }

    setBannerPlayer(activePlayer);

    if (timeoutRef.current !== null) {
      window.clearTimeout(timeoutRef.current);
    }

    timeoutRef.current = window.setTimeout(() => {
      setBannerPlayer(null);
      timeoutRef.current = null;
    }, 2000);
    /* eslint-enable react-hooks/set-state-in-effect */
  }, [activePlayer, isGameplayPhase, turnKey]);

  return bannerPlayer;
}