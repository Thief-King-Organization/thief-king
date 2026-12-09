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

  // Whether it is my turn to play, independent of an in-flight request. The card
  // overlay uses this so it does not switch to "info" mode while a play is sent.
  const isMyPlayTurn =
    Boolean(tableState) &&
    isGameplayPhase &&
    Boolean(me?.esTurno);

  const canPlayCard = isMyPlayTurn && !submittingPlayCard;

  // When my turn ends, drop the selection made during it so the overlay does not
  // stay open; when a new turn starts, clear the previous turn's error.
  const [previousIsMyPlayTurn, setPreviousIsMyPlayTurn] = useState(isMyPlayTurn);
  if (previousIsMyPlayTurn !== isMyPlayTurn) {
    setPreviousIsMyPlayTurn(isMyPlayTurn);
    if (isMyPlayTurn) {
      setPlayCardError(null);
    } else {
      setSelectedCard(null);
      setGataLadronaMode(null);
    }
  }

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
    isMyPlayTurn,
    selectCard,
    cancelSelectedCard,
    confirmPlayCard,
    gataLadronaMode,
    setGataLadronaMode,
  };
}