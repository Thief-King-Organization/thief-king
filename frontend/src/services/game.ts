export type CardDTO = {
    id: number;
    tipoId: string;
    categoria: string | null;
    palo: string | null;
    numero: number | null;
    descripcion: string | null;
};

export type HandDTO = {
    gameId: number;
    ronda: number;
    cartas: CardDTO[];
};

export type RoundEventDTO = {
    gameId: number;
    ronda: number;
    fase: "SHUFFLING" | "DEALT" | "BIDS";
};

export type PlayerTableStateDTO = {
  jugadorId: number;
  alias: string;
  jugadorIndex: number;
  cartasRestantes: number;
  bazasGanadas: number;
  apuesta: number | null;
  esYo: boolean;
  esTurno: boolean;
  cartaEnMesa: CardDTO | null;
};

export type TableStateDTO = {
  gameId: number;
  ronda: number;
  faseRonda: string | null;
  turnoJugadorIndex: number | null;
  liderJugadorIndex: number | null;
  jugadores: PlayerTableStateDTO[];
  miMano: CardDTO[];
};

export async function getMyHand(gameId: number): Promise<HandDTO> {
    const token = localStorage.getItem("token");

    const response = await fetch(`http://localhost:8080/api/games/${gameId}/hand`, {
        method: "GET",
        headers: {
            "Content-Type": "application/json",
            Authorization: `Bearer ${token}`,
        },
    });

    if (!response.ok) {
        throw new Error("No se pudo obtener la mano");
    }

    return response.json();
}

export async function getTableState(gameId: number): Promise<TableStateDTO> {
    const token = localStorage.getItem("token");

    const response = await fetch(`http://localhost:8080/api/games/${gameId}/table-state`, {
        method: "GET",
        headers: {
            "Content-Type": "application/json",
            Authorization: `Bearer ${token}`,
        },
    });

    if (!response.ok) {
        throw new Error("No se pudo obtener el estado de la mesa");
    }

    return response.json();
}