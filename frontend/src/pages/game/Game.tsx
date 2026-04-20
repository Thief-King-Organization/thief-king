import { useParams } from "react-router-dom";
import { useMemo, useState } from "react";
import { useGame } from "../../hooks/useGame";
import "../../styles/game.css";
import type { PlayerTableStateDTO } from "../../services/game";

type SeatPosition = {
  x: number;
  y: number;
};

type RivalProps = {
  readonly jugador: PlayerTableStateDTO;
  readonly position: SeatPosition;
};

type BettingModalProps = {
  readonly roundNumber: number;
  readonly currentPlayer: PlayerTableStateDTO | null;
  readonly me: PlayerTableStateDTO | null;
  readonly isMyTurn: boolean;
  readonly isLastPlayer: boolean;
  readonly selectedBet: number | null;
  readonly onSelectBet: (bet: number) => void;
  readonly onConfirmBet: () => void;
  readonly isBetDisabled: (bet: number) => boolean;
  readonly submittingBet: boolean;
  readonly myHand: { id: number; tipoId: string }[];
  readonly previousBet: { alias: string; amount: number } | null;
  readonly minimumValidBet: number | null;
  readonly allPlayers: PlayerTableStateDTO[];
};

function getPolygonSeatPositions(totalOpponents: number): SeatPosition[] {
  switch (totalOpponents) {
    case 2:
      // Dos vértices arriba izquierda / arriba derecha
      return [
        { x: -320, y: -120 },
        { x: 320, y: -120 },
      ];

    case 3:
      // Triángulo: izquierda, arriba, derecha
      return [
        { x: -350, y: 0 },
        { x: 0, y: -260 },
        { x: 350, y: 0 },
      ];

    case 4:
      // Trapecio: dos laterales y dos arriba
      return [
        { x: -390, y: 40 },
        { x: -160, y: -240 },
        { x: 160, y: -240 },
        { x: 390, y: 40 },
      ];

    case 5:
      // Pentágono abierto
      return [
        { x: -360, y: 140 },
        { x: -360, y: -180 },
        { x: 0, y: -280 },
        { x: 360, y: -180 },
        { x: 360, y: 140 },
      ];

    case 6:
      // Hexágono abierto
      return [
        { x: -360, y: 90 },
        { x: -260, y: -20 },
        { x: -110, y: -230 },
        { x: 110, y: -230 },
        { x: 260, y: -20 },
        { x: 360, y: 90 },
      ];

    case 7:
      // Heptágono abierto
      return [
        { x: -370, y: 110 },
        { x: -280, y: 20 },
        { x: -170, y: -140 },
        { x: 0, y: -285 },
        { x: 170, y: -140 },
        { x: 280, y: 20 },
        { x: 370, y: 110 },
      ];

    default:
      return [];
  }
}

function Rival({ jugador, position }: RivalProps) {
  return (
    <div
      className="player"
      style={{
        left: "50%",
        top: "50%",
        transform: `translate(-50%, -50%) translate(${position.x}px, ${position.y}px)`,
      }}
    >
      <div className="player-name">
        <span>{jugador.alias}</span>
        {jugador.apuesta !== null && (
          <span className="player-bet-badge">{jugador.apuesta}</span>
        )}
      </div>

      <div className="cards-back">
        {Array.from({ length: jugador.cartasRestantes }).map((_, i) => (
          <div key={`${jugador.jugadorIndex}-card-${i}`} className="card-back" />
        ))}
      </div>
    </div>
  );
}

function BettingModal({
  roundNumber,
  currentPlayer,
  me,
  isMyTurn,
  isLastPlayer,
  selectedBet,
  onSelectBet,
  onConfirmBet,
  isBetDisabled,
  submittingBet,
  myHand,
  previousBet,
  minimumValidBet,
  allPlayers,
}: BettingModalProps) {
  return (
    <div className="betting-modal-overlay">
      <div className="betting-modal">
        {/* Player Roster - todos los jugadores */}
        <div className="player-roster">
          {allPlayers.map((player) => (
            <div
              key={player.jugadorIndex}
              className={`player-chip ${player.esTurno ? "player-chip--active" : ""} ${player.esYo ? "player-chip--me" : ""} ${player.apuesta !== null ? "player-chip--done" : ""}`}
            >
              <span className="player-chip-alias">
                {player.esYo ? "Tú" : player.alias}
              </span>
              <span className="player-chip-bet">
                {player.apuesta !== null ? player.apuesta : "—"}
              </span>
            </div>
          ))}
        </div>

        <span className="betting-modal-kicker betting-modal-kicker--title">Fase de apuestas</span>

        {/* Título "Haz tu apuesta" eliminado por feedback - ver C1.11 */}

        {isMyTurn ? (
          <p className="betting-modal-message betting-modal-message--active">
            Es tu turno para apostar. Selecciona la cantidad de bazas que crees que ganarás esta ronda.
          </p>
        ) : (
          <p className="betting-modal-message betting-modal-message--waiting">
            Esperando que el jugador <strong>{currentPlayer?.alias ?? "el jugador activo"}</strong> haga su apuesta.
          </p>
        )}

        {previousBet && (
          <div className="previous-bet-banner">
            <span className="previous-bet-icon" aria-hidden="true">🗡️</span>
            <span className="previous-bet-text">
              {previousBet.alias} apostó {previousBet.amount} bazas
            </span>
          </div>
        )}

        {isLastPlayer && minimumValidBet !== null && (
          <p className="betting-modal-restriction-notice">
            Eres el último jugador. Tu apuesta debe elevar el total de bazas a más de {roundNumber} para evitar un cero colectivo.
          </p>
        )}

        <div className="betting-hand-preview">
          <span className="betting-hand-preview-title">Tu mano</span>

          <div className="betting-hand-cards">
            {myHand.map((card) => (
              <img
                key={card.id}
                className="betting-hand-card"
                src={`/cards/${card.tipoId}.png`}
                alt={`Card ${card.tipoId}`}
              />
            ))}
          </div>
        </div>

        <div className="betting-options">
          {Array.from({ length: roundNumber + 1 }).map((_, bet) => {
            const disabled = submittingBet || isBetDisabled(bet);
            const isForbidden = minimumValidBet !== null && bet < minimumValidBet;
            const isPreselected = selectedBet === bet && !isMyTurn && me?.apuesta === null;
            // C1.11: Si el usuario ya apostó, mostrar su apuesta con highlight pero sin interacción
            const hasAlreadyBet = me?.apuesta !== null;
            const isMyBet = hasAlreadyBet && me?.apuesta === bet;
            // Si ya apostó, usar su apuesta como "seleccionada" visualmente
            const effectiveSelectedBet = hasAlreadyBet ? me?.apuesta : selectedBet;

            return (
              <button
                key={bet}
                type="button"
                className={`bet-option ${effectiveSelectedBet === bet && isMyTurn ? "bet-option--selected" : ""} ${isPreselected ? "bet-option--preselected" : ""} ${isForbidden ? "bet-option--forbidden" : ""} ${isMyBet ? "bet-option--locked" : ""} ${hasAlreadyBet ? "bet-option--no-interact" : ""}`}
                onClick={() => !hasAlreadyBet && onSelectBet(bet)}
                disabled={disabled || isForbidden || hasAlreadyBet}
                aria-label={isForbidden && minimumValidBet !== null ? `No disponible: mínimo ${minimumValidBet} para que total > ${roundNumber}` : undefined}
                style={hasAlreadyBet ? { pointerEvents: 'none' } : undefined}
              >
                {bet}
                {isForbidden && minimumValidBet !== null && (
                  <span className="forbidden-bet-hint">
                    Mín: {minimumValidBet}
                  </span>
                )}
              </button>
            );
          })}
        </div>

        <div className="betting-modal-footer">
          {/* Footer eliminado - apuesta ya visible en el roster superior (C1.11) */}
          {isMyTurn && me?.apuesta === null && (
            <button
              type="button"
              className="bet-confirm-button"
              onClick={onConfirmBet}
              disabled={selectedBet === null || submittingBet}
            >
              {submittingBet ? "Confirmando..." : "Confirmar apuesta"}
            </button>
          )}
        </div>
      </div>
    </div>
  );
}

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

  const [selectedBet, setSelectedBet] = useState<number | null>(null);
  const [betError, setBetError] = useState<string | null>(null);

  const orderedPlayers = useMemo(() => {
    if (!tableState) {
      return [];
    }

    return [...tableState.jugadores].sort((a, b) => a.jugadorIndex - b.jugadorIndex);
  }, [tableState]);

  const me = orderedPlayers.find((player) => player.esYo) ?? null;
  const currentPlayer =
    orderedPlayers.find((player) => player.esTurno) ?? null;

  const myIndex = orderedPlayers.findIndex((player) => player.esYo);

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

  const showShuffleOverlay = uiPhase === "SHUFFLING";
  const showHandPreviewOverlay = uiPhase === "HAND_PREVIEW";
  const showBettingModal = isBettingPhase && uiPhase === "BETTING";

  // Minimum valid bet for last player: must make total > number of cards
  // If totalPreviousBets = 3 and ronda = 4, minimum valid bet = 4 - 3 + 1 = 2
  // Because: 3 + 2 = 5 > 4 (cards), but 3 + 1 = 4 = cards (invalid)
  const minimumValidBet = useMemo(() => {
    if (!tableState || !isBettingPhase || !me || !isMyTurn) {
      return null;
    }

    const playersWithoutBet = orderedPlayers.filter((player) => player.apuesta === null);

    if (playersWithoutBet.length !== 1 || playersWithoutBet[0].jugadorIndex !== me.jugadorIndex) {
      return null;
    }

    const totalPreviousBets = orderedPlayers.reduce((sum, player) => {
      return sum + (player.apuesta ?? 0);
    }, 0);

    // Minimum bet to make total > ronda (number of cards)
    return tableState.ronda - totalPreviousBets + 1;
  }, [tableState, isBettingPhase, me, isMyTurn, orderedPlayers]);

  const isLastPlayer = minimumValidBet !== null;


  const previousBet = useMemo(() => {
    if (!betEvent || betEvent.lastBetAmount === undefined || betEvent.lastPlayerIndex === undefined) {
      return null;
    }
    const player = orderedPlayers.find(
      (p) => p.jugadorIndex === betEvent.lastPlayerIndex
    );
    return player ? { alias: player.alias, amount: betEvent.lastBetAmount } : null;
  }, [betEvent, orderedPlayers]);

  function isBetDisabled(bet: number) {
    if (!tableState) {
      return true;
    }

    if (bet < 0 || bet > tableState.ronda) {
      return true;
    }

    // Last player rule: disable any bet where (previousTotal + bet) <= ronda
    // This ensures total bets > number of cards (project variant rule)
    if (minimumValidBet !== null && bet < minimumValidBet) {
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
      setBetError(error instanceof Error ? error.message : "No se pudo realizar la apuesta");
    }
  }

  if (loading || !tableState) {
    return (
      <div className="game-loading-container">
        <div className="game-loading">Preparando la mesa de operaciones...</div>
      </div>
    );
  }

  return (
    <div className="game-container">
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
        <span className="round-badge">Round {tableState.ronda}</span>
      </div>

      <div className="table">
        <div className="play-area" />

        {rivals.map((player, index) => (
          <Rival
            key={player.jugadorIndex}
            jugador={player}
            position={positions[index]}
          />
        ))}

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
          minimumValidBet={minimumValidBet}
          allPlayers={orderedPlayers}
        />
      )}

      {betError && <div className="bet-error-banner">{betError}</div>}
    </div>
  );
}