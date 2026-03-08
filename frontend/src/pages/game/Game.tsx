import { useParams } from "react-router-dom";
import { useGame } from "../../hooks/useGame";
import "../../styles/game.css";

export default function Game() {
    const { gameId } = useParams<{ gameId: string }>();
    const { phase, statusText, hand, error } = useGame(Number(gameId ?? 0));

    if (!gameId) {
        return (
            <div className="game-container">
                <p>Partida no encontrada.</p>
            </div>
        );
    }

    return (
        <div className="game-container">
            {error && <div className="game-error">{error}</div>}

            {phase === "shuffling" ? (
                <div className="shuffling-screen">
                    <div className="deck-spinner">🂠</div>
                    <h1>{statusText}</h1>
                </div>
            ) : (
                <div className="table-screen">
                    <div className="player player-top">
                        <div className="player-name">Jugador superior</div>
                        <div className="opponent-hand">
                            {Array.from({ length: hand?.ronda ?? 0 }).map((_, index) => (
                                <div key={index} className="card-back" />
                            ))}
                        </div>
                    </div>

                    <div className="player player-left">
                        <div className="player-name">Jugador izquierda</div>
                        <div className="opponent-hand vertical">
                            {Array.from({ length: hand?.ronda ?? 0 }).map((_, index) => (
                                <div key={index} className="card-back" />
                            ))}
                        </div>
                    </div>

                    <div className="player player-right">
                        <div className="player-name">Jugador derecha</div>
                        <div className="opponent-hand vertical">
                            {Array.from({ length: hand?.ronda ?? 0 }).map((_, index) => (
                                <div key={index} className="card-back" />
                            ))}
                        </div>
                    </div>

                    <div className="center-area">
                        <div className="deck-pile">
                            <div className="card-back large" />
                        </div>

                        <div className="played-cards">
                            <div className="played-card empty-slot">?</div>
                        </div>
                    </div>

                    <div className="player-self">
                        <div className="player-name">
                            Tú {hand ? `— Ronda ${hand.ronda}` : ""}
                        </div>

                        <div className="my-hand">
                            {hand?.cartas.map((card) => (
                                <div key={card.id} className="my-card">
                                    <div className="card-top">
                                        {card.numero ?? card.tipoId}
                                    </div>
                                    <div className="card-bottom">
                                        {card.palo ?? card.categoria ?? ""}
                                    </div>
                                </div>
                            ))}
                        </div>
                    </div>
                </div>
            )}
        </div>
    );
}