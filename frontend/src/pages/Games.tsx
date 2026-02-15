import { usePublicGames } from "../hooks/usePublicGames";

export default function Games() {
  const { games, status, wsConnected } = usePublicGames();

  return (
    <div style={{ padding: 16 }}>
      <h1>Partidas</h1>

      <div style={{ opacity: 0.8, marginBottom: 12 }}>
        Estado: {status} · WS: {wsConnected ? "conectado" : "desconectado"}
      </div>

      {games.length === 0 ? (
        <p>No hay partidas públicas.</p>
      ) : (
        <ul>
          {games.map((g) => (
            <li key={g.id}>
              Sala #{g.id} — max {g.maxJugadores} - actual {g.jugadoresActuales}
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}