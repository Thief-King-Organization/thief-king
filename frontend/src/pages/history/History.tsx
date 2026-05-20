import { useNavigate } from "react-router-dom";
import { PATHS } from "../../routes/paths";
import { useHistory } from "../../hooks/useHistory";
import {
    HistoryFilters,
    GameCard,
    HistoryEmpty,
    HistoryError,
} from "./HistoryParts";
import "../../styles/history.css";
import { useState } from "react";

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

    const [currentPage, setCurrentPage] = useState(1);

    const PAGE_SIZE = 5;

    const totalPages = Math.ceil(games.length / PAGE_SIZE);

    const paginatedGames = games.slice(
        (currentPage - 1) * PAGE_SIZE,
        currentPage * PAGE_SIZE
    );

    return (
        <div className="history-screen">  
            <div className="history-top-actions">
                <button
                    className="back-btn-profile"
                    onClick={() => navigate(PATHS.PROFILE)}
                >
                    ← VOLVER AL PERFIL
                </button>

                <button
                    className="back-btn-home"
                    onClick={() => navigate(PATHS.HOME)}
                >
                    VOLVER A LA GUARIDA 
                </button>
            </div>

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
                        <div className="history-results">
                            <div className="history-list-scroll">
                                {paginatedGames.map((game) => (
                                    <GameCard key={game.gameId} game={game} />
                                ))}
                            </div>

                        </div>
                    )}
                    <div className="history-pagination">
                                <button
                                    className="history-pagination-btn"
                                    disabled={currentPage === 1}
                                    onClick={() => setCurrentPage((page) => page - 1)}
                                >
                                    Anterior
                                </button>

                                <span className="history-pagination-info">
                                    {currentPage} / {totalPages}
                                </span>

                                <button
                                    className="history-pagination-btn"
                                    disabled={currentPage === totalPages}
                                    onClick={() => setCurrentPage((page) => page + 1)}
                                >
                                    Siguiente
                                </button>
                            </div>
                </main>
            </div>
        </div>
    );
}
