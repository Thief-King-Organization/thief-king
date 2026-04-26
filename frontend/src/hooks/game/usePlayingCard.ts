import { useState } from "react";
import type { CardDTO, PlayerTableStateDTO, TableStateDTO } from "../../services/game";

type UsePlayingCardParams = {
  tableState: TableStateDTO | null;
  me: PlayerTableStateDTO | null;
  isGameplayPhase: boolean;
  submittingPlayCard: boolean;
  playCardAction: (cardId: number) => Promise<void>;
};

export function usePlayingCard({
  tableState,
  me,
  isGameplayPhase,
  submittingPlayCard,
  playCardAction,
}: UsePlayingCardParams) {
  const [selectedCard, setSelectedCard] = useState<CardDTO | null>(null);
  const [playCardError, setPlayCardError] = useState<string | null>(null);

  const canPlayCard =
    Boolean(tableState) &&
    isGameplayPhase &&
    Boolean(me?.esTurno) &&
    !submittingPlayCard;

  function selectCard(card: CardDTO) {
    if (!canPlayCard) {
      return;
    }

    setPlayCardError(null);
    setSelectedCard(card);
  }

  function cancelSelectedCard() {
    setSelectedCard(null);
  }

  async function confirmPlayCard() {
    if (!selectedCard) {
      return;
    }

    try {
      setPlayCardError(null);
      await playCardAction(selectedCard.id);
      setSelectedCard(null);
    } catch (error) {
      setPlayCardError(
        error instanceof Error ? error.message : "No se pudo jugar la carta"
      );
    }
  }

  return {
    selectedCard,
    playError: playCardError,
    canPlayCard,
    selectCard,
    cancelSelectedCard,
    confirmPlayCard,
  };
}