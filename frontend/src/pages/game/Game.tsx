import { useParams } from "react-router-dom";
import { useMemo } from "react";
import { useGame } from "../../hooks/game/useGame";
import "../../styles/game.css";
import { getPolygonSeatPositions } from "../../utils/game";
import { BettingModal } from "../game/BettingModal";
import { useBetting } from "../../hooks/game/useBetting";
import { Rival } from "./Rival";
import { useTurnBanner } from "../../hooks/game/useTurnBunner";

export default function Game() {
  const { gameId } = useParams();
  const numericGameId = Number(gameId);

  const {
    tableState,
    loading,
    uiPhase,
    submittingBet,
    makeBetAction,
    betEvent,
  } = useGame(numericGameId);

  const orderedPlayers = useMemo(() => {
    if (!tableState) {
      return [];
    }

    return [...tableState.jugadores].sort((a, b) => a.jugadorIndex - b.jugadorIndex);
  }, [tableState]);

  const me = orderedPlayers.find((player) => player.esYo) ?? null;
  const currentPlayer = orderedPlayers.find((player) => player.esTurno) ?? null;
  const myIndex = orderedPlayers.findIndex((player) => player.esYo);
  const activePlayerIndex = tableState?.turnoJugadorIndex ?? null;
  const activePlayer = orderedPlayers.find(player => player.jugadorIndex === activePlayerIndex) || null;
  const isGameplayPhase = tableState?.faseRonda === "JUEGO";
  const turnBannerPlayer = useTurnBanner({
    activePlayer,
    isGameplayPhase,
  });
  const rotatedPlayers =
    myIndex >= 0
      ? [
          ...orderedPlayers.slice(myIndex),
          ...orderedPlayers.slice(0, myIndex),
        ]
      : orderedPlayers;

  const rivals = rotatedPlayers.slice(1);
  const positions = getPolygonSeatPositions(rivals.length);

  const isBettingPhase = tableState?.faseRonda === "APUESTAS";
  const isMyTurn = Boolean(isBettingPhase && me?.esTurno && me.apuesta === null);

  const {
    selectedBet,
    setSelectedBet,
    betError,
    nonValidBet,
    isLastPlayer,
    previousBet,
    isBetDisabled,
    handleConfirmBet,
  } = useBetting({
    tableState,
    orderedPlayers,
    me,
    isBettingPhase: Boolean(isBettingPhase),
    isMyTurn,
    betEvent,
    makeBetAction,
  });

  const showShuffleOverlay = uiPhase === "SHUFFLING";
  const showHandPreviewOverlay = uiPhase === "HAND_PREVIEW";
  const showBettingModal = isBettingPhase && uiPhase === "BETTING";

  if (loading || !tableState) {
    return (
      <div className="game-loading-container">
        <div className="game-loading">Preparando la mesa de operaciones...</div>
      </div>
    );
  }

  return (
    <div className="game-container">

      {turnBannerPlayer && (
        <div className="turn-banner">
          <strong>{turnBannerPlayer.esYo ? "Es tu turno ¡Adelante!" : "Es el turno de " + turnBannerPlayer.alias}</strong>
        </div>
      )}

      {showShuffleOverlay && (
        <div className="phase-overlay">
          <div className="phase-overlay-card">
            <span className="phase-overlay-kicker">Nueva ronda</span>
            <h2>Barajando las cartas...</h2>
            <p>La tripulación reparte el destino de esta mano.</p>
          </div>
        </div>
      )}

      {showHandPreviewOverlay && (
        <div className="phase-overlay">
          <div className="phase-overlay-card">
            <span className="phase-overlay-kicker">Tu mano</span>
            <h2>Revisa tus cartas</h2>
            <p>Observa bien tu mano antes de decidir la apuesta.</p>
          </div>
        </div>
      )}

      <div className="round-info">
        <span className="round-badge">Ronda {tableState.ronda}</span>
      </div>

      <div className="table">
        <div className="play-area" />

        {rivals.map((player, index) => (
          <Rival
            key={player.jugadorIndex}
            jugador={player}
            position={positions[index]}
            isActive={player.jugadorIndex === currentPlayer?.jugadorIndex}
          />
        ))}

        <div className="my-hand">
          {tableState.miMano.map((card) => (
            <img
              key={card.id}
              className="card"
              src={`/cards/${card.tipoId}.png`}
              alt={`Card ${card.tipoId}`}
            />
          ))}
        </div>

        {me && (
          <div className={`my-seat ${me.esTurno ? "my-seat--active" : ""}`}>
            <div className="player-name">
              <span>{me.alias}</span>
              {me.apuesta !== null && (
                <span className="player-bet-badge">{me.apuesta}</span>
              )}
            </div>
          </div>
        )}
      </div>

      {showBettingModal && (
        <BettingModal
          roundNumber={tableState.ronda}
          currentPlayer={currentPlayer}
          me={me}
          isMyTurn={isMyTurn}
          isLastPlayer={isLastPlayer}
          selectedBet={selectedBet}
          onSelectBet={setSelectedBet}
          onConfirmBet={handleConfirmBet}
          isBetDisabled={isBetDisabled}
          submittingBet={submittingBet}
          myHand={tableState.miMano}
          previousBet={previousBet}
          nonValidBet={nonValidBet}
          allPlayers={orderedPlayers}
        />
      )}

      {betError && <div className="bet-error-banner">{betError}</div>}
    </div>
  );
}