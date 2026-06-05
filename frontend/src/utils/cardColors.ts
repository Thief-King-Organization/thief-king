import type { CardDTO } from "../services/game";

export function getWinningCardBorderColor(winningCard: CardDTO | null): string {
  if (!winningCard) return "var(--tk-gold-muted)";

  // Special card categories
  switch (winningCard.categoria) {
    case "LADRON":
      return "var(--tk-suit-gray, #808080)";
    case "VIUDA_NEGRA":
      return "var(--tk-red-blood)";
    case "REY_LADRON":
      return "var(--tk-gold-muted)";
    case "HUIDA":
      return "var(--tk-suit-brown, #8B4513)";
    case "GATA_LADRONA":
      // Backend already resolves mode in winningCard, default to gray if unexpected
      return "var(--tk-suit-gray, #808080)";
    case "GUANTE_BLANCO":
      return "var(--tk-suit-white, #FFFFFF)";
  }

  // Normal suit cards
  switch (winningCard.palo) {
    case "AMARILLO":
      return "var(--tk-suit-yellow, #FFD700)";
    case "MORADO":
      return "var(--tk-suit-purple, #800080)";
    case "NEGRO":
      return "var(--tk-suit-black, #000000)";
    case "VERDE":
      return "var(--tk-suit-green, #228B22)";
    default:
      return "var(--tk-gold-muted)";
  }
}