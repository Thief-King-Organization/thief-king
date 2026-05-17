import "../../styles/game.css";
import type { PlayerTableStateDTO } from "../../services/game";
import { type SeatPosition } from "../../utils/game";

type RivalProps = {
  readonly player: PlayerTableStateDTO;
  readonly position: SeatPosition;
  readonly isActive: boolean;
};


export function Rival({ player, position, isActive }: RivalProps) {
  return (
    <div
      className={`player ${isActive ? "player--active" : ""}`}
      style={{
        left: "50%",
        top: "50%",
        transform: `translate(-50%, -50%) translate(${position.x}px, ${position.y}px)`,
      }}
    >
      <div className="cards-back">
        {Array.from({ length: player.cardsLeft }).map((_, i) => (
          <div key={`${player.playerIndex}-card-${i}`} className="card-back" />
        ))}
      </div>

      <div className="player-name">
        <span>{player.alias}</span>
        {player.bet !== null && (
          <span className="player-bet-badge">{player.bet}</span>
        )}
      </div>

    </div>
  );
}