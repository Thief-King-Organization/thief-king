import "../../styles/game.css";
import type { PlayerTableStateDTO } from "../../services/game";
import { type SeatPosition } from "../../utils/game";

type RivalProps = {
  readonly jugador: PlayerTableStateDTO;
  readonly position: SeatPosition;
  readonly isActive: boolean;
};


export function Rival({ jugador, position, isActive }: RivalProps) {
  return (
    <div
      className={`player ${isActive ? "player--active" : ""} ${jugador.inactive ? "player--inactive" : ""}`}
      style={{
        left: "50%",
        top: "50%",
        transform: `translate(-50%, -50%) translate(${position.x}px, ${position.y}px)`,
      }}
    >
      <div className="cards-back">
        {Array.from({ length: jugador.cartasRestantes }).map((_, i) => (
          <div key={`${jugador.jugadorIndex}-card-${i}`} className="card-back" />
        ))}
      </div>

      <div className="player-name">
        <span>{jugador.alias}</span>
        {jugador.inactive && (
          <span className="player-left-badge">leave_game</span>
        )}
        {!jugador.inactive && jugador.apuesta !== null && (
          <span className="player-bet-badge">{jugador.apuesta}</span>
        )}
      </div>

    </div>
  );
}