import type { RoundScoreDTO } from "../../services/game";

interface RoundScoreSummaryProps {
  roundScores: RoundScoreDTO[];
  roundNumber: number;
  duration: number;
  onDismiss: () => void;
}

export function RoundScoreSummary({
  roundScores,
  roundNumber,
  duration,
  onDismiss,
}: RoundScoreSummaryProps) {

  const roundWinners = roundScores.filter((score) => score.isWinner);
  const roundWinnerNames = roundWinners.map((score) => score.alias).join(", ");

  return (
    <div className="score-summary-overlay" onClick={onDismiss}>
      <div
        className="score-summary-panel"
        onClick={(e) => e.stopPropagation()}
        role="dialog"
        aria-labelledby="score-summary-title"
        aria-modal="true"
      >
        <header className="score-summary-header-row">
          <span className="score-summary-kicker">Ronda {roundNumber}</span>
          <h2 id="score-summary-title">Resumen de Puntos</h2>
          <button
            type="button"
            className="score-summary-dismiss"
            onClick={onDismiss}
            aria-label="Cerrar resumen"
          >
            X
          </button>
        </header>

        <section className="score-summary-winners">
          <span className="score-summary-winners-label">Ganadores de la ronda:</span>
          <strong>{roundWinners.length > 0 ? roundWinnerNames : "¿Nadie? Que decepción..."}</strong>
        </section>

        <div className="score-summary-table" role="table" aria-label="Tabla de puntuación de ronda">
          <div className="score-summary-header" role="row">
            <span className="score-summary-cell" role="columnheader">Jugador</span>
            <span className="score-summary-cell" role="columnheader">Apuesta</span>
            <span className="score-summary-cell" role="columnheader">Bazas ganadas</span>
            <span className="score-summary-cell" role="columnheader">Puntos</span>
            <span className="score-summary-cell" role="columnheader">Bonus</span>
            <span className="score-summary-cell" role="columnheader">Total ronda</span>
            <span className="score-summary-cell score-summary-cell--total" role="columnheader">Total partida</span>
          </div>

          {roundScores.map((playerScore) => {
            const isPositive = playerScore.roundBasePoints >= 0;
            let rowModifierClass = "";

            if (playerScore.isWinner) {
              rowModifierClass = "score-summary-row--winner";
            } else if (playerScore.roundTotalPoints < 0) {
              rowModifierClass = "score-summary-row--loser";
            }

            return (
              <div
                key={playerScore.alias}
                className={`
                score-summary-row
                ${rowModifierClass}
                
              `}
                role="row"
              >
                <span
                  className="score-summary-cell score-summary-cell--alias"
                  role="cell"
                >
                  {playerScore.alias}
                </span>
                <span className="score-summary-cell" role="cell">{playerScore.bet}</span>
                <span className="score-summary-cell" role="cell">{playerScore.wonTricks}</span>
                <span
                  className={`score-summary-cell ${isPositive ? "score-summary-cell--positive" : "score-summary-cell--negative"}`}
                  role="cell"
                >
                  {playerScore.roundBasePoints >= 0 ? "+" : ""}{playerScore.roundBasePoints}
                </span>
                <span
                  className={`score-summary-cell ${playerScore.trickBonusPoints > 0 ? "score-summary-cell--positive" : ""}`}
                  role="cell"
                >
                  {playerScore.trickBonusPoints > 0 ? `+${playerScore.trickBonusPoints}` : "—"}
                </span>
                <span className="score-summary-cell" role="cell">
                  {playerScore.roundTotalPoints >= 0 ? "+" : ""}{playerScore.roundTotalPoints}
                </span>

                <span className="score-summary-cell score-summary-cell--total" role="cell">
                  {playerScore.accumulatedScore >= 0 ? "+" : ""}{playerScore.accumulatedScore}
                </span>
              </div>
            );
          })}
        </div>

        <footer className="score-summary-footer">
          <button
            type="button"
            className="score-summary-continue"
            onClick={onDismiss}
          >
            Continuar
          </button>
          <div className="score-summary-timer-wrapper">
            <div
              className="score-summary-timer-bar"
              style={{ animationDuration: `${duration}ms` }}
            />
          </div>
        </footer>
      </div>
    </div>
  );
}