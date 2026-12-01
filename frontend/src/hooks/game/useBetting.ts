import { useMemo, useState } from "react";
import type { PlayerTableStateDTO, TableStateDTO } from "../../services/game";

type UseBettingParams = {
  tableState: TableStateDTO| null;
  orderedPlayers: PlayerTableStateDTO[];
  me: PlayerTableStateDTO | null;
  isBettingPhase: boolean;
  isMyTurn: boolean;
  makeBetAction: (bet: number) => Promise<void>;
};

export function useBetting({
  tableState,
  orderedPlayers,
  me,
  isBettingPhase,
  isMyTurn,
  makeBetAction,
}: UseBettingParams) {
  const [selectedBet, setSelectedBet] = useState<number | null>(null);
  const [betError, setBetError] = useState<string | null>(null);

  // When my betting turn ends, drop the pending selection; when it starts, clear
  // the previous error.
  const [previousIsMyTurn, setPreviousIsMyTurn] = useState(isMyTurn);
  if (previousIsMyTurn !== isMyTurn) {
    setPreviousIsMyTurn(isMyTurn);
    if (isMyTurn) {
      setBetError(null);
    } else {
      setSelectedBet(null);
    }
  }

  const nonValidBet = useMemo(() => {
    if (!tableState || !isBettingPhase || !me || !isMyTurn) {
      return null;
    }

    const activePlayers = orderedPlayers.filter((p) => !p.inactive);

    const playersWithoutBet = activePlayers.filter(
      (player) => player.apuesta === null
    );

    if (
      playersWithoutBet.length !== 1 ||
      playersWithoutBet[0].jugadorIndex !== me.jugadorIndex
    ) {
      return null;
    }

    const totalPreviousBets = activePlayers.reduce((sum, player) => {
      return sum + (player.apuesta ?? 0);
    }, 0);

    return tableState.ronda - totalPreviousBets;
  }, [tableState, isBettingPhase, me, isMyTurn, orderedPlayers]);

  const isLastPlayer = nonValidBet !== null;

  const previousBet = null;

  function isBetDisabled(bet: number) {
    if (!tableState) {
      return true;
    }

    if (bet < 0 || bet > tableState.ronda) {
      return true;
    }

    if (nonValidBet !== null && bet === nonValidBet) {
      return true;
    }

    return false;
  }

  async function handleConfirmBet() {
    if (selectedBet === null) {
      return;
    }

    try {
      setBetError(null);
      await makeBetAction(selectedBet);
      setSelectedBet(null);
    } catch (error) {
      setBetError(
        error instanceof Error
          ? error.message
          : "No se pudo realizar la apuesta"
      );
    }
  }

  return {
    selectedBet,
    setSelectedBet,
    betError,
    nonValidBet,
    isLastPlayer,
    previousBet,
    isBetDisabled,
    handleConfirmBet,
  };
}