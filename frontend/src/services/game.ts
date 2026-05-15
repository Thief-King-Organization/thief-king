export type CardDTO = {
    id: number;
    typeId: string;
    category: string | null;
    suit: string | null;
    number: number | null;
    description: string | null;
};

export type HandDTO = {
    gameId: number;
    round: number;
    cards: CardDTO[];
};

export type RoundEventDTO = {
    gameId: number;
    round: number;
    phase: "SHUFFLING" | "DEALT" | "BETS" | "GAMEPLAY" | "SCORE_SUMMARY";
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
  playerId: number;
  alias: string;
  playerIndex: number;
  cardsLeft: number;
  wonTricks: number;
  bet: number | null;
  isMe: boolean;
  isTurn: boolean;
  cardOnTable: CardDTO | null;
};

export type TableStateDTO = {
  gameId: number;
  round: number;
  roundPhase: string | null;
  currentTrick: number | null;
  playerTurnIndex: number | null;
  playerLeaderIndex: number | null;
  players: PlayerTableStateDTO[];
  myHand: CardDTO[];
  winningCard: CardDTO | null;
  winningPlayerAlias: string | null;
  winningPlayerIndex: number | null;
  roundResults: RoundScoreDTO[] | null;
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