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
    // The backend announces the start of trick play as "JUEGO".
    fase: "SHUFFLING" | "DEALT" | "BETS" | "GAMEPLAY" | "JUEGO" | "SCORE_SUMMARY" | "GAME_FINISHED";
};

export type BetDTO = {
  bet: number;
};

export type BetUpdateEventDTO = {
  gameId: number;
  roundNumber: number;
  phase: "BETS" | "GAMEPLAY";
  currentTurn: number | null;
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
  inactive?: boolean;
};

export type TableStateDTO = {
  gameId: number;
  ronda: number;
  numRondas: number;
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
    return apiFetch<HandDTO>(API_ENDPOINTS.GAMES.HAND(gameId));
}

export async function getTableState(gameId: number): Promise<TableStateDTO> {
    return apiFetch<TableStateDTO>(API_ENDPOINTS.GAMES.TABLE_STATE(gameId));
}

export async function makeBet(gameId: number, dto: BetDTO): Promise<void> {
    return apiFetch<void>(API_ENDPOINTS.GAMES.BET(gameId), {
        method: "POST",
        body: JSON.stringify(dto),
    });
}

export async function playCard(gameId: number, dto: PlayCardDTO): Promise<void> {
    return apiFetch<void>(API_ENDPOINTS.GAMES.PLAY_CARD(gameId), {
        method: "POST",
        body: JSON.stringify(dto),
    });
}

export async function acknowledgeRoundSummary(gameId: number): Promise<void> {
    return apiFetch<void>(API_ENDPOINTS.GAMES.ROUND_SUMMARY_ACK(gameId), {
        method: "POST",
    });
}

export async function getFinalRanking(gameId: number): Promise<FinalRankingDTO> {
    return apiFetch<FinalRankingDTO>(API_ENDPOINTS.GAMES.RANKING(gameId));
}

export function leaveGame(id: number): Promise<void> {
    return apiFetch<void>(API_ENDPOINTS.LOBBY.LEAVE_GAME(id), {
        method: "POST",
        skipAuthLogout: true,
    });
}
