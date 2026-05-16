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

  const previousTurnKeyRef = useRef<string | null>(null);

  useEffect(() => {
    if (!isGameplayPhase || !activePlayer || !turnKey) {
      previousTurnKeyRef.current = null;
      setBannerPlayer(null);
      return;
    }

    if (previousTurnKeyRef.current === turnKey) {
      return;
    }

    previousTurnKeyRef.current = turnKey;
    setBannerPlayer(activePlayer);

    const timeoutId = window.setTimeout(() => {
      setBannerPlayer(null);
    }, 2000);

    return () => window.clearTimeout(timeoutId);
  }, [activePlayer, isGameplayPhase, turnKey]);

  return bannerPlayer;
}