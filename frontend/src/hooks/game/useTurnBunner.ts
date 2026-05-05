import { useEffect, useRef, useState } from "react";
import type { PlayerTableStateDTO } from "../../services/game";

type UseTurnBannerParams = {
  activePlayer: PlayerTableStateDTO | null;
  isGameplayPhase: boolean;
};

export function useTurnBanner({
  activePlayer,
  isGameplayPhase,
}: UseTurnBannerParams) {
  const [bannerPlayer, setBannerPlayer] =
    useState<PlayerTableStateDTO | null>(null);

  const previousPlayerIndexRef = useRef<number | null>(null);

  useEffect(() => {
    if (!isGameplayPhase || !activePlayer) {
      previousPlayerIndexRef.current = null;
      setBannerPlayer(null);
      return;
    }

    const currentPlayerIndex = activePlayer.jugadorIndex;

    if (previousPlayerIndexRef.current === currentPlayerIndex) {
      return;
    }

    previousPlayerIndexRef.current = currentPlayerIndex;
    setBannerPlayer(activePlayer);

    const timeoutId = window.setTimeout(() => {
      setBannerPlayer(null);
    }, 2000);

    return () => window.clearTimeout(timeoutId);
  }, [activePlayer?.jugadorIndex, isGameplayPhase]);

  return bannerPlayer;
}