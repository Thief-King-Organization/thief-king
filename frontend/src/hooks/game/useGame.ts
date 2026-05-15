import { useCallback, useEffect, useRef, useState } from "react";
import { createStompClient } from "../../realtime/stompClient";
import { makeBet, getTableState, type RoundEventDTO, type TableStateDTO, 
  type BetUpdateEventDTO, playCard, type GataLadronaMode, type RoundScoreDTO } from "../../services/game";

type UiPhase = "IDLE" | "SHUFFLING" | "HAND_PREVIEW" | "BETTING" | "GAMEPLAY" | "SCORE_SUMMARY";

export function useGame(gameId: number) {
  const [tableState, setTableState] = useState<TableStateDTO | null>(null);
  const [loading, setLoading] = useState(true);
  const [roundEvent, setRoundEvent] = useState<RoundEventDTO | null>(null);
  const [submittingBet, setSubmittingBet] = useState(false);
  const [betEvent, setBetEvent] = useState<BetUpdateEventDTO | null>(null);
  const [uiPhase, setUiPhase] = useState<UiPhase>("IDLE");
  const [roundScores, setRoundScores] = useState<RoundScoreDTO[] | null>(null);

  const previewTimeoutRef = useRef<number | null>(null);
  const scoreSummaryTimeoutRef = useRef<number | null>(null);
  const scoreDelayTimeoutRef = useRef<number | null>(null);
  const [submittingPlayCard, setSubmittingPlayCard] = useState(false);
  
  const SCORE_SUMMARY_DURATION = 3000000;
  const PREVIEW_DURATION = 2500;

  const loadState = useCallback(async () => {
    try {
      const state = await getTableState(gameId);
      setTableState(state);
    } finally {
      setLoading(false);
    }
  }, [gameId]);

  const dismissScoreSummary = useCallback(() => {
    if (scoreSummaryTimeoutRef.current) {
      window.clearTimeout(scoreSummaryTimeoutRef.current);
      scoreSummaryTimeoutRef.current = null;
    }
    setUiPhase("BETTING");
    setRoundScores(null);
    loadState();
  }, [loadState]);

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
        const event: RoundEventDTO = JSON.parse(msg.body);
        setRoundEvent(event);

        clearTimers();

        if (event.phase === "SHUFFLING") {
          setUiPhase("SHUFFLING");
          return;
        }

        if (event.phase === "DEALT") {
          await loadState();
          setUiPhase("HAND_PREVIEW");

          previewTimeoutRef.current = window.setTimeout(() => {
            setUiPhase((current) => (current === "HAND_PREVIEW" ? "BETTING" : current));
          }, PREVIEW_DURATION);

          return;
        }

        if (event.phase === "BETS") {
          await loadState();

          setUiPhase((current) => {
            if (current === "SHUFFLING" || current === "HAND_PREVIEW") {
              return "HAND_PREVIEW";
            }
            return "BETTING";
          });

          previewTimeoutRef.current = window.setTimeout(() => {
            setUiPhase("BETTING");
          }, PREVIEW_DURATION);

          return;
        }

        if (event.phase === "GAMEPLAY") {
          await loadState();
          setUiPhase("GAMEPLAY");
          return;
        }

        if (event.phase === "SCORE_SUMMARY") {
          return;
        }

        await loadState();
      });

      client.subscribe(`/topic/game/${gameId}/score`, async (msg) => {
        const scores: RoundScoreDTO[] = JSON.parse(msg.body);
        scoreDelayTimeoutRef.current = window.setTimeout(() => {
        setRoundScores(scores);
        setUiPhase("SCORE_SUMMARY");

        scoreSummaryTimeoutRef.current = window.setTimeout(() => {
          setUiPhase("BETTING");
          setRoundScores(null);
          loadState();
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
    };

    client.activate();

    return () => {
      clearTimers();
      client.deactivate();
    };
  }, [gameId, loadState]);

  return {
    tableState,
    loading,
    roundEvent,
    betEvent,
    uiPhase,
    roundScores,
    submittingBet,
    makeBetAction,
    submittingPlayCard,
    playCardAction,
    reload: loadState,
    dismissScoreSummary,
    scoreSummaryDuration: SCORE_SUMMARY_DURATION,
  };
}