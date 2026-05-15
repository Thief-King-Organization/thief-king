import { useMemo, useState } from "react";
import type { PlayerTableStateDTO, TableStateDTO } from "../../services/game";

type UseBettingParams = {
  tableState: TableStateDTO| null;
  orderedPlayers: PlayerTableStateDTO[];
  me: PlayerTableStateDTO | null;
  isBettingPhase: boolean;
  isMyTurn: boolean;
  betEvent: {
    lastBetAmount?: number;
    lastPlayerIndex?: number;
  } | null;
  makeBetAction: (bet: number) => Promise<void>;
};

export function useBetting({
  tableState,
  orderedPlayers,
  me,
  isBettingPhase,
  isMyTurn,
  betEvent,
  makeBetAction,
}: UseBettingParams) {
  const [selectedBet, setSelectedBet] = useState<number | null>(null);
  const [betError, setBetError] = useState<string | null>(null);

  const nonValidBet = useMemo(() => {
    if (!tableState || !isBettingPhase || !me || !isMyTurn) {
      return null;
    }

    const playersWithoutBet = orderedPlayers.filter(
      (player) => player.bet === null
    );

    if (
      playersWithoutBet.length !== 1 ||
      playersWithoutBet[0].playerIndex !== me.playerIndex
    ) {
      return null;
    }

    const totalPreviousBets = orderedPlayers.reduce((sum, player) => {
      return sum + (player.bet ?? 0);
    }, 0);

    return tableState.round - totalPreviousBets;
  }, [tableState, isBettingPhase, me, isMyTurn, orderedPlayers]);

  const isLastPlayer = nonValidBet !== null;

  const previousBet = useMemo(() => {
    if (
      betEvent?.lastBetAmount === undefined ||
      betEvent?.lastPlayerIndex === undefined
    ) {
      return null;
    }

    const player = orderedPlayers.find(
      (p) => p.playerIndex === betEvent.lastPlayerIndex
    );

    return player
      ? { alias: player.alias, amount: betEvent.lastBetAmount }
      : null;
  }, [betEvent, orderedPlayers]);

  function isBetDisabled(bet: number) {
    if (!tableState) {
      return true;
    }

    if (bet < 0 || bet > tableState.round) {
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