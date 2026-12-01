import { useNavigate, useParams } from "react-router-dom";
import { useEffect, useMemo, useRef, useState } from "react";
import { useGame } from "../../hooks/game/useGame";
import { useBackgroundMusic } from "../../hooks/useBackgroundMusic";
import "../../styles/game.css";
import { getPolygonSeatPositions } from "../../utils/game";
import { getWinningCardBorderColor } from "../../utils/cardColors";
import { BettingModal } from "../game/BettingModal";
import { RoundScoreSummary } from "./RoundScoreSummary";
import { useBetting } from "../../hooks/game/useBetting";
import { Rival } from "./Rival";
import { useTurnBanner } from "../../hooks/game/useTurnBanner";
import { usePlayingCard } from "../../hooks/game/usePlayingCard";
import { Modal } from "../../components/Modal";
import { PATHS } from "../../routes/paths";
import type { CardDTO } from "../../services/game";
import GameChat from "../../components/GameChat";
import { HierarchyHelpModal } from "./HierarchyHelpModal";
import { GameSoundControl } from "../../components/GameSoundControl";

export default function Game() {
  const { gameId } = useParams();
  const numericGameId = Number(gameId);

  const {
    tableState,
    loading,
    uiPhase,
    roundScores,
    gameFinished,
    submittingBet,
    makeBetAction,
    submittingPlayCard,
    playCardAction,
    dismissScoreSummary,
    scoreSummaryDuration,
    leaveGame,
    stompClient,
  } = useGame(numericGameId);

  const orderedPlayers = useMemo(() => {
    if (!tableState) {
      return [];
    }

    return [...tableState.jugadores].sort((a, b) => a.jugadorIndex - b.jugadorIndex);
  }, [tableState]);

  const me = orderedPlayers.find((player) => player.esYo) ?? null;
  const currentPlayer = orderedPlayers.find((player) => player.esTurno) ?? null;
  const myIndex = orderedPlayers.findIndex((player) => player.esYo);
  const isGameplayPhase = tableState?.faseRonda === "JUEGO";

  const turnKey =
    tableState && currentPlayer
      ? [
          tableState.ronda,
          tableState.bazaActual,
          currentPlayer.jugadorIndex,
        ].join("-")
      : null;

  const turnBannerPlayer = useTurnBanner({
    activePlayer: currentPlayer,
    isGameplayPhase,
    turnKey,
  });

  const rotatedPlayers =
    myIndex >= 0
      ? [
          ...orderedPlayers.slice(myIndex),
          ...orderedPlayers.slice(0, myIndex),
        ]
      : orderedPlayers;

  const rivals = rotatedPlayers.slice(1);
  const positions = getPolygonSeatPositions(rivals.length);

  const isBettingPhase = tableState?.faseRonda === "APUESTAS";
  const isBlockingUiPhase = uiPhase === "SHUFFLING" || uiPhase === "HAND_PREVIEW" || uiPhase === "SCORE_SUMMARY";

  const showHandPreviewOverlay = uiPhase === "HAND_PREVIEW";
  const showBettingModal = isBettingPhase && !isBlockingUiPhase;
  const showScoreSummary = uiPhase === "SCORE_SUMMARY" && roundScores && roundScores.length > 0;

  const isMyTurn = Boolean(isBettingPhase && me?.esTurno && me.apuesta === null);

  const navigate = useNavigate();
  const { setTrack } = useBackgroundMusic();
  const numRounds = tableState?.numRondas ?? 10;
  const isFinalRound = tableState?.ronda === numRounds;

  const {
    selectedBet,
    setSelectedBet,
    betError,
    nonValidBet,
    isLastPlayer,
    previousBet,
    isBetDisabled,
    handleConfirmBet,
  } = useBetting({
    tableState,
    orderedPlayers,
    me,
    isBettingPhase: Boolean(isBettingPhase),
    isMyTurn,
    makeBetAction,
  });

  const [showWinningPanel, setShowWinningPanel] = useState(false);
  const [showHierarchyHelp, setShowHierarchyHelp] = useState(false);
  const [showInfo, setShowInfo] = useState(false);
  const [showLeaveGameModal, setShowLeaveGameModal] = useState(false);
  const [isLeavingGame, setIsLeavingGame] = useState(false);
  const leavingRef = useRef(false);

  const activePlayerCount = tableState?.jugadores.filter(j => !j.inactive).length ?? 0;
  const isThreePlayerGame = activePlayerCount === 3;

  const handleLeaveGame = async () => {
    setIsLeavingGame(true);
    leavingRef.current = true;
    try {
      await leaveGame();
    } catch {
      // Error logged by the hook — navigate away regardless
    } finally {
      navigate(PATHS.GAMES, { replace: true });
    }
  };

  const {
    selectedCard,
    playError,
    canPlayCard,
    isMyPlayTurn,
    selectCard,
    cancelSelectedCard,
    confirmPlayCard,
    gataLadronaMode,
    setGataLadronaMode,
  } = usePlayingCard({
    tableState,
    me,
    isGameplayPhase,
    submittingPlayCard,
    playCardAction,
  });

  const [isDraggingOverPlayArea, setIsDraggingOverPlayArea] = useState(false);

  const handleCardDragStart = (event: React.DragEvent<HTMLButtonElement>, card: CardDTO) => {
    if (!canPlayCard) return;

    event.dataTransfer.setData("cardId", String(card.id));
  };

  const handlePlayAreaDragOver = (event: React.DragEvent<HTMLDivElement>) => {
    if (!canPlayCard) return;

    event.preventDefault();
    setIsDraggingOverPlayArea(true);
  };

  const handlePlayAreaDragLeave = () => {
    setIsDraggingOverPlayArea(false);
  };

  const handlePlayAreaDrop = (event: React.DragEvent<HTMLDivElement>) => {
    event.preventDefault();
    setIsDraggingOverPlayArea(false);

    if (!canPlayCard || !tableState) return;

    const cardId = Number(event.dataTransfer.getData("cardId"));
    const droppedCard = tableState.miMano.find((card) => card.id === cardId);

    if (!droppedCard) return;

    selectCard(droppedCard);
  };

  useEffect(() => {
    if (gameFinished && !leavingRef.current) {
      navigate(`/game/${numericGameId}/ranking`, { replace: true });
    }
  }, [gameFinished, navigate, numericGameId]);

  useEffect(() => {
    setShowInfo(false);
  }, [selectedCard]);

  useEffect(() => {
    setTrack("battle");
    return () => setTrack("menu");
  }, [setTrack]);

  if (loading || !tableState) {
    return (
      <div className="game-loading-container">
        <div className="game-loading">Preparando la mesa de operaciones...</div>
      </div>
    );
  }

  return (
    <div className="game-container">

      {turnBannerPlayer && (
        <div className="turn-banner">
          <strong>{turnBannerPlayer.esYo ? "Es tu turno ¡Adelante!" : "Es el turno de " + turnBannerPlayer.alias}</strong>
        </div>
      )}

      {showHandPreviewOverlay && (
        <div className="phase-overlay">
          <div className="phase-overlay-card">
            <span className="phase-overlay-kicker">¡Barajando!</span>
            <h2>Prepárate para apostar</h2>
            <p>Observa bien tu mano antes de decidir la apuesta</p>
          </div>
        </div>
      )}

      <div className="round-info">
        <div className={`round-badge ${isFinalRound ? "round-badge--final" : ""}`}>
          Ronda {tableState?.ronda}/{numRounds} {tableState?.faseRonda === "JUEGO" &&
            tableState?.bazaActual !== null &&
            tableState?.bazaActual !== undefined && (
              <span className="trick-badge-inline">
                · Baza {tableState.bazaActual}/{tableState.ronda}
              </span>
            )}
        </div>
      </div>

      <div className="game-top-actions">
        <GameSoundControl />

        {(isBettingPhase || isGameplayPhase) && (
          <button
            className="hierarchy-help-toggle"
            onClick={() => setShowHierarchyHelp(prev => !prev)}
            title="Jerarquía de cartas"
            aria-label="Ayuda de jerarquía de cartas"
          >
            ?
          </button>
        )}

        <button
          className="winning-panel-toggle"
          onClick={() => setShowWinningPanel(prev => !prev)}
        >
          {showWinningPanel ? "Ocultar" : "Ver carta ganadora"}
        </button>
      </div>

      {showWinningPanel && tableState.winningCard && (
        <div className="winning-card-drawer">
          <h3>Ganando</h3>

          <img
            src={`/cards/${tableState.winningCard.tipoId}.png`}
            alt="Carta ganadora"
          />

          <span>{tableState.winningPlayerAlias ?? "Jugador"}</span>
        </div>
      )}

      <div
        className="table"
        style={{
          "--table-border-color": tableState?.winningCard
            ? getWinningCardBorderColor(tableState.winningCard)
            : "var(--tk-gold-muted)",
        } as React.CSSProperties}
      >
        <div
          className={`play-area ${isDraggingOverPlayArea ? "play-area--drag-over" : ""}`}
          onDragOver={handlePlayAreaDragOver}
          onDragLeave={handlePlayAreaDragLeave}
          onDrop={handlePlayAreaDrop}
        >
          {tableState.lastPlayedCard && (
            <div className="played-card-slot">
              <img
                className="table-played-card"
                src={`/cards/${tableState.lastPlayedCard.tipoId}.png`}
                alt={`Carta jugada por ${tableState.lastPlayedPlayerAlias ?? "Jugador"}`}
              />

              <span className="played-card-player">
                {tableState.lastPlayedPlayerIndex === me?.jugadorIndex
                  ? "Tú"
                  : tableState.lastPlayedPlayerAlias}
              </span>
            </div>
          )}
        </div>

        {rivals.map((player, index) => (
          <Rival
            key={player.jugadorIndex}
            jugador={player}
            position={positions[index]}
            isActive={player.jugadorIndex === currentPlayer?.jugadorIndex}
          />
        ))}

        <div className="my-hand">
          {tableState.miMano.map((card) => (
            <button
              key={card.id}
              type="button"
              className={`card-button ${
                selectedCard?.id === card.id ? "card-button--selected" : ""
              }`}
              onClick={() => selectCard(card)}
              draggable={canPlayCard}
              onDragStart={(event) => handleCardDragStart(event, card)}
            >
              <img
                className="card"
                src={`/cards/${card.tipoId}.png`}
                alt={`Card ${card.tipoId}`}
              />
            </button>
          ))}
        </div>
        
        {isMyPlayTurn && selectedCard?.categoria === "GATA_LADRONA" && !gataLadronaMode && (
          <div className="play-modal-overlay" onClick={cancelSelectedCard}>
            <div className="gata-mode-modal" onClick={(event) => event.stopPropagation()}>
              <span className="gata-mode-kicker">Gata Ladrona</span>

              <h2>Elige cómo jugarla</h2>

              <div className="gata-mode-actions">
                <button
                  type="button"
                  className="gata-mode-choice gata-mode-choice--escape"
                  onClick={() => setGataLadronaMode("HUIDA")}
                >
                  Huida
                </button>

                <button
                  type="button"
                  className="gata-mode-choice gata-mode-choice--escape"
                  onClick={() => setGataLadronaMode("LADRON")}
                >
                  Ladrón
                </button>
              </div>

              <button
                type="button"
                className="gata-mode-close"
                onClick={cancelSelectedCard}
                aria-label="Cerrar"
              >
                X
              </button>
            </div>
          </div>
        )}

        {selectedCard && (
          selectedCard.categoria !== "GATA_LADRONA" || gataLadronaMode || !isMyPlayTurn
        ) && (
          <div className="play-modal-overlay" onClick={cancelSelectedCard}>
            <div className="play-card-confirm" onClick={(event) => event.stopPropagation()}>
              {/* Prompt */}
              <span>
                {isMyPlayTurn
                  ? (selectedCard.categoria === "GATA_LADRONA"
                      ? `¿Jugar esta carta como ${gataLadronaMode === "HUIDA" ? "Huida" : "Ladrón"}?`
                      : "¿Jugar esta carta?")
                  : selectedCard.descripcion
                      ? "Información de la carta"
                      : "Sin descripción disponible"}
              </span>

              {/* Info section */}
              {selectedCard.descripcion && (
                isMyPlayTurn ? (
                  <>
                    <button
                      className="play-card-info-toggle"
                      type="button"
                      onClick={(e) => { e.stopPropagation(); setShowInfo(prev => !prev); }}
                    >
                      {showInfo ? "Info ▴" : "Info ▾"}
                    </button>
                    {showInfo && <p className="play-card-info-desc">{selectedCard.descripcion}</p>}
                  </>
                ) : (
                  <p className="play-card-info-desc">{selectedCard.descripcion}</p>
                )
              )}

              {/* Buttons */}
              <div className="play-card-buttons">
                {isMyPlayTurn ? (
                  <>
                    <button
                      type="button"
                      className="play-card-button play-card-button--confirm"
                      onClick={confirmPlayCard}
                      disabled={submittingPlayCard}
                    >
                      {submittingPlayCard ? "Jugando..." : "Jugar carta"}
                    </button>
                    <button
                      type="button"
                      className="play-card-button play-card-button--cancel"
                      onClick={cancelSelectedCard}
                    >
                      Cancelar
                    </button>
                  </>
                ) : (
                  <button
                    type="button"
                    className="play-card-button play-card-button--cancel"
                    onClick={cancelSelectedCard}
                  >
                    Cerrar
                  </button>
                )}
              </div>
            </div>
          </div>
        )}
        {me && (
          <div className={`my-seat ${me.esTurno ? "my-seat--active" : ""}`}>
            <div className="player-name">
              <span>{me.alias}</span>
              {me.apuesta !== null && (
                <span className="player-bet-badge" title="Apuesta">
                  A: {me.apuesta}
                </span>
              )}

              {me.bazasGanadas !== null && (
                <span className="player-won-tricks-badge" title="Bazas ganadas">
                  G: {me.bazasGanadas}
                </span>
              )}
            </div>
          </div>
        )}
        <GameChat
            gameId={numericGameId}
            alias={me?.alias ?? "Jugador"}
            stompClient={stompClient}
        />
      </div>

      {showBettingModal && (
        <BettingModal
          roundNumber={tableState.ronda}
          currentPlayer={currentPlayer}
          me={me}
          isMyTurn={isMyTurn}
          isLastPlayer={isLastPlayer}
          selectedBet={selectedBet}
          onSelectBet={setSelectedBet}
          onConfirmBet={handleConfirmBet}
          isBetDisabled={isBetDisabled}
          submittingBet={submittingBet}
          myHand={tableState.miMano}
          previousBet={previousBet}
          nonValidBet={nonValidBet}
          allPlayers={orderedPlayers}
        />
      )}

       {showScoreSummary && (
        <RoundScoreSummary
          roundScores={roundScores}
          roundNumber={tableState.ronda}
          onDismiss={dismissScoreSummary}
          duration={scoreSummaryDuration}
        />
      )}

      {betError && <div className="bet-error-banner">{betError}</div>}
      {playError && <div className="bet-error-banner">{playError}</div>}

      <Modal
        isOpen={showLeaveGameModal}
        title="¿Abandonar la partida?"
        variant="danger"
        onConfirm={handleLeaveGame}
        onCancel={() => setShowLeaveGameModal(false)}
        confirmText={isLeavingGame ? "Abandonando..." : "Sí, abandonar"}
        cancelText="Quedarme"
      >
        <p>¿Seguro que quieres abandonar la partida?</p>
        {isThreePlayerGame && (
          <p style={{ marginTop: "0.5rem", fontWeight: "bold" }}>
            Al abandonar, la partida finalizará automáticamente.
          </p>
        )}
      </Modal>

      <HierarchyHelpModal
        isOpen={showHierarchyHelp}
        onClose={() => setShowHierarchyHelp(false)}
      />

      <button
        className="leave-game-btn"
        onClick={() => setShowLeaveGameModal(true)}
        title="Abandonar partida"
      >
        Salir de la partida
      </button>
    </div>
  );
}