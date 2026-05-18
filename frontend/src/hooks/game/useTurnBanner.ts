import { useEffect, useRef, useState } from "react";
import type { PlayerTableStateDTO } from "../../services/game";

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

  useEffect(() => {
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
    setBannerPlayer(activePlayer);

    if (timeoutRef.current !== null) {
      window.clearTimeout(timeoutRef.current);
    }

    timeoutRef.current = window.setTimeout(() => {
      setBannerPlayer(null);
      timeoutRef.current = null;
    }, 2000);
  }, [activePlayer, isGameplayPhase, turnKey]);

  return bannerPlayer;
}