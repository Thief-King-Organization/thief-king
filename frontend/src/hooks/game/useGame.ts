import { useCallback, useEffect, useRef, useState } from "react";
import { createStompClient } from "../../realtime/stompClient";
import type { Client } from "@stomp/stompjs";
import { makeBet, getTableState, acknowledgeRoundSummary, type RoundEventDTO, type TableStateDTO, 
  type BetUpdateEventDTO, playCard, type GataLadronaMode, type RoundScoreDTO, type PlayerLeftGameEventDTO, leaveGame } from "../../services/game";

type UiPhase = "IDLE" | "SHUFFLING" | "HAND_PREVIEW" | "BETTING" | "GAMEPLAY" | "SCORE_SUMMARY" | "GAME_FINISHED";

export function useGame(gameId: number) {
  const [tableState, setTableState] = useState<TableStateDTO | null>(null);
  const [loading, setLoading] = useState(true);
  const [submittingBet, setSubmittingBet] = useState(false);
  const [betEvent, setBetEvent] = useState<BetUpdateEventDTO | null>(null);
  const [uiPhase, setUiPhase] = useState<UiPhase>("IDLE");
  const [roundScores, setRoundScores] = useState<RoundScoreDTO[] | null>(null);
  const [gameFinished, setGameFinished] = useState(false);
  const [playerLeftEvent, setPlayerLeftEvent] = useState<PlayerLeftGameEventDTO | null>(null);

  const previewTimeoutRef = useRef<number | null>(null);
  const scoreSummaryTimeoutRef = useRef<number | null>(null);
  const scoreDelayTimeoutRef = useRef<number | null>(null);
  const scoreAcknowledgedRef = useRef(false);
  const [submittingPlayCard, setSubmittingPlayCard] = useState(false);

  const [stompClient, setStompClient] = useState<Client | null>(null);
  
  const SCORE_SUMMARY_DURATION = 30000;
  const PREVIEW_DURATION = 2500;

  // loadState runs concurrently from several subscriptions; an older response that
  // arrives late must not overwrite a newer table state.
  const loadRequestSeqRef = useRef(0);
  const appliedRequestSeqRef = useRef(0);

  const loadState = useCallback(async () => {
    const requestSeq = ++loadRequestSeqRef.current;
    try {
      const state = await getTableState(gameId);
      if (requestSeq < appliedRequestSeqRef.current) {
        return;
      }
      appliedRequestSeqRef.current = requestSeq;
      setTableState(state);
    } catch (e) {
      console.warn("No se pudo obtener el estado de la mesa", e);
    } finally {
      setLoading(false);
    }
  }, [gameId]);

  const dismissScoreSummary = useCallback(async () => {
    if (scoreAcknowledgedRef.current) {
      return;
    }

    scoreAcknowledgedRef.current = true;

    if (scoreSummaryTimeoutRef.current) {
      window.clearTimeout(scoreSummaryTimeoutRef.current);
      scoreSummaryTimeoutRef.current = null;
    }

    setRoundScores(null);
    setUiPhase("IDLE");

    try {
      await acknowledgeRoundSummary(gameId);
    } catch {
      // Si el backend ya avanzó, no se rompe nada
    }
  }, [gameId]);

  const clearTimers = () => {
    if (previewTimeoutRef.current) {
      window.clearTimeout(previewTimeoutRef.current);
      previewTimeoutRef.current = null;
    }
    if (scoreSummaryTimeoutRef.current) {
      window.clearTimeout(scoreSummaryTimeoutRef.current);
      scoreSummaryTimeoutRef.current = null;
    }
    if (scoreDelayTimeoutRef.current) {
      window.clearTimeout(scoreDelayTimeoutRef.current);
      scoreDelayTimeoutRef.current = null;
    }
  };

  const makeBetAction = useCallback(
    async (bet: number) => {
      setSubmittingBet(true);

      try {
        await makeBet(gameId, { bet });
      } finally {
        setSubmittingBet(false);
      }
    },
    [gameId]
  );

  const playCardAction = useCallback(
    async (cardId: number, gataLadronaMode?: GataLadronaMode) => {
      setSubmittingPlayCard(true);

      try {
        await playCard(gameId, { cardId, gataLadronaMode });
      } finally {
        setSubmittingPlayCard(false);
      }
    },
    [gameId]
  );

  useEffect(() => {
    void loadState();
  }, [loadState]);

  useEffect(() => {
    const client = createStompClient();

    client.onConnect = () => {
      client.subscribe(`/topic/game/${gameId}/round`, async (msg) => {
        setStompClient(client);
        const event: RoundEventDTO = JSON.parse(msg.body);

        clearTimers();
        if (event.fase === "GAME_FINISHED") {
          setGameFinished(true);
          setUiPhase("IDLE");
          setRoundScores(null);
          return;
        }
        if (event.fase === "SHUFFLING") {
          setUiPhase("SHUFFLING");
          return;
        }

        if (event.fase === "DEALT") {
          await loadState();
          setUiPhase("HAND_PREVIEW");

          previewTimeoutRef.current = window.setTimeout(() => {
            setUiPhase((current) => (current === "HAND_PREVIEW" ? "BETTING" : current));
          }, PREVIEW_DURATION);

          return;
        }

        if (event.fase === "BETS") {
          await loadState();

          setUiPhase((current) => {
            if (current === "SHUFFLING" || current === "HAND_PREVIEW") {
              return "HAND_PREVIEW";
            }
            return "BETTING";
          });

          previewTimeoutRef.current = window.setTimeout(() => {
            setUiPhase((current) => (current === "HAND_PREVIEW" ? "BETTING" : current));
          }, PREVIEW_DURATION);

          return;
        }

        if (event.fase === "GAMEPLAY" || event.fase === "JUEGO") {
          await loadState();
          setUiPhase("GAMEPLAY");
          return;
        }

        if (event.fase === "SCORE_SUMMARY") {
          return;
        }

        await loadState();
      });

      client.subscribe(`/topic/game/${gameId}/score`, async (msg) => {
        const scores: RoundScoreDTO[] = JSON.parse(msg.body);

        scoreAcknowledgedRef.current = false;

        scoreDelayTimeoutRef.current = window.setTimeout(() => {
          setRoundScores(scores);
          setUiPhase("SCORE_SUMMARY");

          scoreSummaryTimeoutRef.current = window.setTimeout(() => {
            void dismissScoreSummary();
          }, SCORE_SUMMARY_DURATION);
        }, PREVIEW_DURATION);
      });

      client.subscribe(`/topic/game/${gameId}/bets`, async (msg) => {
        const event: BetUpdateEventDTO = JSON.parse(msg.body);
        setBetEvent(event);
        await loadState();
      });

      client.subscribe(`/topic/table/${gameId}`, async () => {
        await loadState();
      });

      client.subscribe(`/topic/game/${gameId}/player-left`, async (msg) => {
        const event: PlayerLeftGameEventDTO = JSON.parse(msg.body);
        setPlayerLeftEvent(event);
        try {
          await loadState();
        } catch {
          // Game may have finished — table state no longer available
        }
      });

    };

    client.activate();

    return () => {
      clearTimers();
      setStompClient(null);
      client.deactivate();
    };
  }, [gameId, loadState, dismissScoreSummary]);

  const leaveGameAction = useCallback(async () => {
    await leaveGame(gameId);
  }, [gameId]);

  return {
    tableState,
    loading,
    betEvent,
    uiPhase,
    roundScores,
    gameFinished,
    playerLeftEvent,
    submittingBet,
    makeBetAction,
    submittingPlayCard,
    playCardAction,
    reload: loadState,
    dismissScoreSummary,
    scoreSummaryDuration: SCORE_SUMMARY_DURATION,
    stompClient,
    leaveGame: leaveGameAction,
  };
}