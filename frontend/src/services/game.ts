import { apiFetch } from "./api";
import { API_ENDPOINTS } from "./endpoints";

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
    fase: "SHUFFLING" | "DEALT" | "BETS" | "GAMEPLAY" | "SCORE_SUMMARY" | "GAME_FINISHED";
};

export type BetDTO = {
  bet: number;
};

export type BetUpdateEventDTO = {
  gameId: number;
  roundNumber: number;
  phase: "BETS" | "GAMEPLAY";
  currentTurn: number | null;
  lastPlayerIndex: number;
  lastBetAmount: number;
  bets: Record<number, number>;
};

export type PlayerTableStateDTO = {
  jugadorId: number;
  alias: string;
  jugadorIndex: number;
  cartasRestantes: number;
  bazasGanadas: number | null;
  apuesta: number | null;
  esYo: boolean;
  esTurno: boolean;
  cartaEnMesa: CardDTO | null;
  inactivo?: boolean;
};

export type TableStateDTO = {
  gameId: number;
  ronda: number;
  faseRonda: string | null;
  bazaActual: number | null;
  turnoJugadorIndex: number | null;
  liderJugadorIndex: number | null;
  jugadores: PlayerTableStateDTO[];
  miMano: CardDTO[];
  winningCard: CardDTO | null;
  winningPlayerAlias: string | null;
  winningPlayerIndex: number | null;
  lastPlayedCard: CardDTO | null;
  lastPlayedPlayerAlias: string | null;
  lastPlayedPlayerIndex: number | null;
};

export type GataLadronaMode = "HUIDA" | "LADRON";

export type PlayCardDTO = {
  cardId: number;
  gataLadronaMode?: GataLadronaMode;
};

export type RoundScoreDTO = {
  alias: string;
  bet: number;
  wonTricks: number;
  roundBasePoints: number;
  trickBonusPoints: number;
  roundTotalPoints: number;
  accumulatedScore: number;
  isWinner: boolean;
  leftGame?: boolean;
};

export type PlayerLeftGameEventDTO = {
  gameId: number;
  playerId: number;
  alias: string;
  playerIndex: number;
  activePlayerCount: number;
};

export type FinalRankingDTO = {
  gameId: number;
  finalScores: RoundScoreDTO[];
  totalRounds: number;
  achievements: RankingAchievementDTO[];
};

export type RankingAchievementDTO = {
  title: string;
  alias: string;
  value: number;
  description: string;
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

export async function makeBet(gameId: number, dto: BetDTO): Promise<void> {
    const token = localStorage.getItem("token");
    const response = await fetch(`http://localhost:8080/api/games/${gameId}/bet`, {
        method: "POST",
        headers: {
                "Content-Type": "application/json",
                Authorization: `Bearer ${token}`,
            },
        body: JSON.stringify(dto),
    });

    if (!response.ok) {
        let message = "No se pudo realizar la apuesta";

        try {
          const errorBody = await response.json();
          if (typeof errorBody?.message === "string") {
            message = errorBody.message;
          }
        } catch {
          // Ignore parsing errors and keep fallback message
        }

        throw new Error(message);
    }
}

export async function playCard(gameId: number, dto: PlayCardDTO): Promise<void> {
    const token = localStorage.getItem("token");
    const response = await fetch(`http://localhost:8080/api/games/${gameId}/play-card`, {
        method: "POST",
        headers: {
                "Content-Type": "application/json",
                Authorization: `Bearer ${token}`,
            },
        body: JSON.stringify(dto),
    });

    if (!response.ok) {
        let message = "No se pudo jugar la carta";

        try {
          const errorBody = await response.json();
          if (typeof errorBody?.message === "string") {
            message = errorBody.message;
          }
        } catch {
          // Ignore parsing errors and keep fallback message
        }

        throw new Error(message);
    }
}

export async function acknowledgeRoundSummary(gameId: number): Promise<void> {
    const token = localStorage.getItem("token");

    const response = await fetch(`http://localhost:8080/api/games/${gameId}/round-summary/ack`, {
        method: "POST",
        headers: {
            "Content-Type": "application/json",
            Authorization: `Bearer ${token}`,
        },
    });

    if (!response.ok) {
        let message = "No se pudo confirmar el resumen de puntos";

        try {
            const errorBody = await response.json();
            if (typeof errorBody?.message === "string") {
                message = errorBody.message;
            }
        } catch {
            // Ignore parsing errors and keep fallback message
        }

        throw new Error(message);
    }
}

export async function getFinalRanking(gameId: number): Promise<FinalRankingDTO> {
    const token = localStorage.getItem("token");

    const response = await fetch(`http://localhost:8080/api/games/${gameId}/ranking`, {
        method: "GET",
        headers: {
            "Content-Type": "application/json",
            Authorization: `Bearer ${token}`,
        },
    });

    if (!response.ok) {
        throw new Error("No se pudo obtener el ranking final");
    }

    return response.json();
}

export function leaveGame(id: number): Promise<void> {
    return apiFetch<void>(API_ENDPOINTS.LOBBY.LEAVE_GAME(id), {
        method: "POST",
        skipAuthLogout: true,
    });
}

export function finishGame(gameId: number): Promise<void> {
    return apiFetch<void>(`/api/games/${gameId}/finish`, {
        method: "POST",
    });
}