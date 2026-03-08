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
    fase: "SHUFFLING" | "DEALT";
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