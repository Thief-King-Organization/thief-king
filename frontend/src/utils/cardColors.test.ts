import { describe, expect, it } from "vitest";
import { getWinningCardBorderColor } from "./cardColors";
import type { CardDTO } from "../services/game";

function card(categoria: string | null, palo: string | null): CardDTO {
  return { id: 1, tipoId: "X", categoria, palo, numero: null, descripcion: null };
}

describe("getWinningCardBorderColor", () => {
  it("uses the muted gold when there is no winning card", () => {
    expect(getWinningCardBorderColor(null)).toBe("var(--tk-gold-muted)");
  });

  it.each([
    ["LADRON", "var(--tk-suit-gray, #808080)"],
    ["VIUDA_NEGRA", "var(--tk-red-blood)"],
    ["REY_LADRON", "var(--tk-gold-muted)"],
    ["HUIDA", "var(--tk-suit-brown, #8B4513)"],
    ["GATA_LADRONA", "var(--tk-suit-gray, #808080)"],
    ["GUANTE_BLANCO", "var(--tk-suit-white, #FFFFFF)"],
  ])("maps special category %s to %s", (categoria, color) => {
    expect(getWinningCardBorderColor(card(categoria, null))).toBe(color);
  });

  it("gives the special category priority over the suit", () => {
    expect(getWinningCardBorderColor(card("VIUDA_NEGRA", "VERDE"))).toBe("var(--tk-red-blood)");
  });

  it.each([
    ["AMARILLO", "var(--tk-suit-yellow, #FFD700)"],
    ["MORADO", "var(--tk-suit-purple, #800080)"],
    ["NEGRO", "var(--tk-suit-black, #000000)"],
    ["VERDE", "var(--tk-suit-green, #228B22)"],
  ])("maps suit %s to %s for a normal card", (palo, color) => {
    expect(getWinningCardBorderColor(card("NORMAL", palo))).toBe(color);
    expect(getWinningCardBorderColor(card(null, palo))).toBe(color);
  });

  it("falls back to the muted gold for an unknown suit or none", () => {
    expect(getWinningCardBorderColor(card("NORMAL", "AZUL"))).toBe("var(--tk-gold-muted)");
    expect(getWinningCardBorderColor(card(null, null))).toBe("var(--tk-gold-muted)");
  });
});
