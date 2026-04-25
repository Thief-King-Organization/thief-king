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
  const previousIsGameplayPhaseRef = useRef(false);
  const hasInitializedRef = useRef(false);

  useEffect(() => {
    const currentPlayerIndex = activePlayer?.jugadorIndex ?? null;

    if (!hasInitializedRef.current) {
      hasInitializedRef.current = true;
      previousPlayerIndexRef.current = currentPlayerIndex;
      previousIsGameplayPhaseRef.current = isGameplayPhase;
      return;
    }

    const enteredGameplayPhase =
      !previousIsGameplayPhaseRef.current && isGameplayPhase;

    const playerChangedDuringGameplay =
      previousIsGameplayPhaseRef.current &&
      isGameplayPhase &&
      previousPlayerIndexRef.current !== null &&
      currentPlayerIndex !== null &&
      previousPlayerIndexRef.current !== currentPlayerIndex;

    if ((enteredGameplayPhase || playerChangedDuringGameplay) && activePlayer) {
      setBannerPlayer(activePlayer);

      const timeoutId = window.setTimeout(() => {
        setBannerPlayer(null);
      }, 2000);

      previousPlayerIndexRef.current = currentPlayerIndex;
      previousIsGameplayPhaseRef.current = isGameplayPhase;

      return () => window.clearTimeout(timeoutId);
    }

    previousPlayerIndexRef.current = currentPlayerIndex;
    previousIsGameplayPhaseRef.current = isGameplayPhase;
  }, [activePlayer, isGameplayPhase]);

  return bannerPlayer;
}