import { useParams } from "react-router-dom";
import "../../styles/game.css";

export default function Game() {
    const { gameId } = useParams<{ gameId: string }>();

    return (
        <div className="game-container">
            <h1>🃏 Partida #{gameId}</h1>
            <p>La partida ha comenzado. Próximamente: apuestas y juego.</p>
        </div>
    );
}
