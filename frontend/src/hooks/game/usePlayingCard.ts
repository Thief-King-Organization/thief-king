import { useState } from "react";
import type { CardDTO, PlayerTableStateDTO, TableStateDTO } from "../../services/game";
import { useSoundEffect } from "../useSoundEffect";
import { SFX, SFX_VOLUME } from "../../constants/sounds";

type UsePlayingCardParams = {
  tableState: TableStateDTO | null;
  me: PlayerTableStateDTO | null;
  isGameplayPhase: boolean;
  submittingPlayCard: boolean;
  playCardAction: (cardId: number, gataLadronaMode?: "HUIDA" | "LADRON") => Promise<void>;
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
  const [gataLadronaMode, setGataLadronaMode] = useState<"HUIDA" | "LADRON" | null>(null);

  const { play: playPlayCard } = useSoundEffect({
    src: SFX.PLAY_CARD,
    volume: SFX_VOLUME.PLAY_CARD,
  });

  const canPlayCard =
    Boolean(tableState) &&
    isGameplayPhase &&
    Boolean(me?.esTurno) &&
    !submittingPlayCard;

  function selectCard(card: CardDTO) {
    setPlayCardError(null);
    setSelectedCard(card);
  }

  function cancelSelectedCard() {
    setSelectedCard(null);
    setGataLadronaMode(null);
  }

  async function confirmPlayCard() {
    if (!selectedCard) {
      return;
    }

    if (
      selectedCard.categoria === "GATA_LADRONA" &&
      !gataLadronaMode
    ) {
      setPlayCardError(
        "Elige si la Gata Ladrona actúa como Huida o Ladrón"
      );
      return;
    }

    try {
      setPlayCardError(null);
      playPlayCard();
      await playCardAction(
        selectedCard.id,
        selectedCard.categoria === "GATA_LADRONA" 
          ? gataLadronaMode ?? undefined 
          : undefined
      );
      setSelectedCard(null);
      setGataLadronaMode(null);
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
    gataLadronaMode,
    setGataLadronaMode,
  };
}