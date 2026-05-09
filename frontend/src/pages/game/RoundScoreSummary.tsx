import type { RoundScoreDTO } from "../../services/game";

interface RoundScoreSummaryProps {
  roundScores: RoundScoreDTO[];
  roundNumber: number;
  onDismiss: () => void;
}

export function RoundScoreSummary({
  roundScores,
  roundNumber,
  onDismiss,
}: RoundScoreSummaryProps) {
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

        <div className="score-summary-table" role="table" aria-label="Tabla de puntuación de ronda">
          <div className="score-summary-header" role="row">
            <span className="score-summary-cell" role="columnheader">Jugador</span>
            <span className="score-summary-cell" role="columnheader">Apuesta</span>
            <span className="score-summary-cell" role="columnheader">Bazas ganadas</span>
            <span className="score-summary-cell" role="columnheader">Puntos</span>
            <span className="score-summary-cell" role="columnheader">Bonus</span>
            <span className="score-summary-cell score-summary-cell--total" role="columnheader">Total</span>
          </div>

          {roundScores.map((playerScore) => {
            const isPositive = playerScore.roundPoints >= 0;
            return (
              <div key={playerScore.alias} className="score-summary-row" role="row">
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
                  {playerScore.roundPoints >= 0 ? "+" : ""}{playerScore.roundPoints}
                </span>
                <span
                  className={`score-summary-cell ${playerScore.trickBonusPoints > 0 ? "score-summary-cell--positive" : ""}`}
                  role="cell"
                >
                  {playerScore.trickBonusPoints > 0 ? `+${playerScore.trickBonusPoints}` : "—"}
                </span>
                <span
                  className={`score-summary-cell score-summary-cell--total ${playerScore.accumulatedScore >= 0 ? "" : "score-summary-cell--negative"}`}
                  role="cell"
                >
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
        </footer>
      </div>
    </div>
  );
}