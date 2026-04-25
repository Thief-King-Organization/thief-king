import "../../styles/game.css";
import type { PlayerTableStateDTO } from "../../services/game";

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
  readonly nonValidBet: number | null;
  readonly allPlayers: PlayerTableStateDTO[];
};

export function BettingModal({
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
  nonValidBet,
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
              className={`player-chip ${player.esTurno ? "player-chip--active" : ""} ${player.esYo ? "player-chip--me" : ""} ${player.apuesta === null ? "" : "player-chip--done"}`}
            >
              <span className="player-chip-alias">
                {player.esYo ? "Tú" : player.alias}
              </span>
              <span className="player-chip-bet">
                {player.apuesta ?? "—"}
              </span>
            </div>
          ))}
        </div>

        <span className="betting-modal-kicker betting-modal-kicker--title">Fase de apuestas</span>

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

        {isLastPlayer && nonValidBet !== null && (
          <p className="betting-modal-restriction-notice">
            Eres el último jugador. Tu apuesta debe hacer que la suma de bazas ganadas apostadas de los jugadores sea distinta a {roundNumber} para evitar un cero colectivo.
          </p>
        )}

        <div className="betting-options">
          {Array.from({ length: roundNumber + 1 }).map((_, bet) => {
            const disabled = submittingBet || isBetDisabled(bet);
            const isPreselected = selectedBet === bet && !isMyTurn && me?.apuesta === null;
            const hasAlreadyBet = me?.apuesta !== null;
            const isMyBet = hasAlreadyBet && me?.apuesta === bet;
            const effectiveSelectedBet = hasAlreadyBet ? me?.apuesta : selectedBet;

            return (
              <button
                key={bet}
                type="button"
                className={`bet-option ${effectiveSelectedBet === bet && isMyTurn ? "bet-option--selected" : ""} ${isPreselected ? "bet-option--preselected" : ""} ${isMyBet ? "bet-option--locked" : ""} ${hasAlreadyBet ? "bet-option--no-interact" : ""}`}
                onClick={() => !hasAlreadyBet && onSelectBet(bet)}
                disabled={disabled || hasAlreadyBet}
                aria-label={ nonValidBet !== null ? `No disponible: distinto a ${nonValidBet} para que total diferente a ${roundNumber}` : undefined}
                style={hasAlreadyBet ? { pointerEvents: 'none' } : undefined}
              >
                {bet}
                { nonValidBet !== null }
              </button>
            );
          })}
        </div>

        <div className="betting-modal-footer">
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