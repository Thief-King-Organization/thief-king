import { useNavigate } from "react-router-dom";
import { PATHS } from "../routes/paths";
import { useHistory } from "../hooks/useHistory";
import {
    HistoryFilters,
    GameCard,
    HistoryEmpty,
    HistoryError,
} from "./history/HistoryParts";
import "../styles/history.css";

export default function History() {
    const navigate = useNavigate();
    const {
        games,
        status,
        error,
        filters,
        setFromDate,
        setToDate,
        setPlayerAlias,
        refetch,
    } = useHistory();

    const handleSearch = () => refetch();

    const handleReset = () => {
        setFromDate("");
        setToDate("");
        setPlayerAlias("");
    };

    return (
        <div className="history-screen">
            <button className="back-btn" onClick={() => navigate(PATHS.HOME)}>
                ← VOLVER A LA GUARIDA
            </button>

            <div className="history-container">
                <header className="history-header">
                    <h1 className="history-title">Mis Golpes</h1>
                    <div className="divider-gold" />
                </header>

                <HistoryFilters
                    from={filters.from ?? ""}
                    to={filters.to ?? ""}
                    playerAlias={filters.playerAlias ?? ""}
                    onFromChange={setFromDate}
                    onToChange={setToDate}
                    onAliasChange={setPlayerAlias}
                    onSearch={handleSearch}
                    onReset={handleReset}
                />

                <main className="history-main">
                    {status === "loading" && (
                        <div className="history-loading">
                            <div className="history-loading-spinner" />
                            <span>Cargando historial...</span>
                        </div>
                    )}

                    {status === "error" && (
                        <HistoryError
                            message={error ?? "Error desconocido"}
                            onRetry={refetch}
                        />
                    )}

                    {status === "ready" && games.length === 0 && (
                        <HistoryEmpty />
                    )}

                    {status === "ready" && games.length > 0 && (
                        <div className="history-list">
                            {games.map((game) => (
                                <GameCard key={game.gameId} game={game} />
                            ))}
                        </div>
                    )}
                </main>
            </div>
        </div>
    );
}
