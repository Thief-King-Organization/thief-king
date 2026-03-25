import { useParams } from "react-router-dom";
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
      <div className="player-name">{jugador.alias}</div>

      <div className="cards-back">
        {Array.from({ length: jugador.cartasRestantes }).map((_, i) => (
          <div key={`${jugador.jugadorIndex}-card-${i}`} className="card-back" />
        ))}
      </div>
    </div>
  );
}

export default function Game() {
  const { gameId } = useParams();
  const numericGameId = Number(gameId);

  const { tableState, loading, bettingPhaseJustStarted } = useGame(numericGameId);

  if (loading || !tableState) {
    return (
      <div className="game-loading-container">
        <div className="game-loading">Preparando la mesa de madera...</div>
      </div>
    );
  }

  const jugadoresOrdenados = [...tableState.jugadores].sort(
    (a, b) => a.jugadorIndex - b.jugadorIndex
  );

  const miIndex = jugadoresOrdenados.findIndex((j) => j.esYo);

  const jugadoresRotados = [
    ...jugadoresOrdenados.slice(miIndex),
    ...jugadoresOrdenados.slice(0, miIndex),
  ];

  const rivales = jugadoresRotados.slice(1);
  const posiciones = getPolygonSeatPositions(rivales.length);

  return (
    <div className="game-container">
      <div className="round-info">
        <span className="round-badge">Ronda {tableState.ronda}</span>
      </div>
      {bettingPhaseJustStarted && (
        <div className="phase-overlay">
          <div className="phase-overlay-card">
            <span className="phase-overlay-kicker">Nueva fase</span>
            <h2>Comienzan las apuestas</h2>
            <p>Revisa tu mano y prepárate para apostar.</p>
          </div>
        </div>
      )}
      <div className="table">
        {/* Zona central de baza libre de obstáculos */}
        <div className="play-area">
          {/* Aquí irán las cartas jugadas en la baza actual */}
        </div>

        {rivales.map((jugador, i) => (
          <Rival
            key={jugador.jugadorIndex}
            jugador={jugador}
            position={posiciones[i]}
          />
        ))}

        <div className="my-hand">
          {tableState.miMano.map((carta) => (
            <img
              key={carta.id}
              className="card"
              src={`/cards/${carta.tipoId}.png`}
              alt={`Carta ${carta.tipoId}`}
            />
          ))}
        </div>
      </div>
    </div>
  );
}