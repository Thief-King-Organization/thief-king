import { useParams } from "react-router-dom";
import { useGame } from "../../hooks/useGame";
import "../../styles/game.css";
import type { PlayerTableStateDTO } from "../../services/game";

type SeatPosition = {
  x: number;
  y: number;
};

type RivalProps = {
  jugador: PlayerTableStateDTO;
  position: SeatPosition;
};

function getPolygonSeatPositions(totalOpponents: number): SeatPosition[] {
  switch (totalOpponents) {
    case 2:
      return [
        { x: -220, y: -120 },
        { x: 220, y: -120 },
      ];

    case 3:
      return [
        { x: -260, y: -40 },
        { x: 0, y: -170 },
        { x: 260, y: -40 },
      ];

    case 4:
      return [
        { x: -300, y: 40 },
        { x: -150, y: -170 },
        { x: 150, y: -170 },
        { x: 300, y: 40 },
      ];

    case 5:
      return [
        { x: -300, y: 60 },
        { x: -190, y: -120 },
        { x: 0, y: -190 },
        { x: 190, y: -120 },
        { x: 300, y: 60 },
      ];

    case 6:
      return [
        { x: -320, y: 70 },
        { x: -240, y: -70 },
        { x: -80, y: -190 },
        { x: 80, y: -190 },
        { x: 240, y: -70 },
        { x: 320, y: 70 },
      ];

    case 7:
      return [
        { x: -330, y: 90 },
        { x: -270, y: -20 },
        { x: -170, y: -150 },
        { x: 0, y: -210 },
        { x: 170, y: -150 },
        { x: 270, y: -20 },
        { x: 330, y: 90 },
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
        transform: `translate(${position.x}px, ${position.y}px)`,
      }}
    >
      <div className="player-name">{jugador.alias}</div>

      <div className="cards-back">
        {Array.from({ length: jugador.cartasRestantes }).map((_, i) => (
          <div key={i} className="card-back" />
        ))}
      </div>
    </div>
  );
}

export default function Game() {
  const { gameId } = useParams();
  const numericGameId = Number(gameId);

  const { tableState, loading } = useGame(numericGameId);

  if (loading || !tableState) {
    return <div className="game-loading">Cargando mesa...</div>;
  }

  const jugadoresOrdenados = [...tableState.jugadores].sort(
    (a, b) => a.jugadorIndex - b.jugadorIndex
  );

  const miIndex = jugadoresOrdenados.findIndex((j) => j.esYo);

  // rotar array para que yo sea el primero
  const jugadoresRotados = [
    ...jugadoresOrdenados.slice(miIndex),
    ...jugadoresOrdenados.slice(0, miIndex),
  ];

  // quitarme a mí para los rivales
  const rivales = jugadoresRotados.slice(1);
  const posiciones = getPolygonSeatPositions(rivales.length);

  return (
    <div className="game-container">
      <div className="table">
        {rivales.map((jugador, i) => (
          <Rival
            key={jugador.jugadorIndex}
            jugador={jugador}
            position={posiciones[i]}
          />
        ))}

        <div className="table-center">Ronda {tableState.ronda}</div>

        <div className="my-hand">
          {tableState.miMano.map((carta) => (
            <img
              key={carta.id}
              className="card"
              src={`/cards/${carta.tipoId}.png`}
              alt={carta.tipoId}
            />
          ))}
        </div>
      </div>
    </div>
  );
}

