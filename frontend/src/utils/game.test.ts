import { describe, expect, it } from "vitest";
import { getPolygonSeatPositions } from "./game";

describe("getPolygonSeatPositions", () => {
  it.each([2, 3, 4, 5, 6, 7])("returns one seat per opponent for %i opponents", (n) => {
    expect(getPolygonSeatPositions(n)).toHaveLength(n);
  });

  it.each([2, 3, 4, 5, 6, 7])("lays out %i opponents symmetrically left to right", (n) => {
    const seats = getPolygonSeatPositions(n);
    for (let i = 0; i < seats.length - 1; i++) {
      expect(seats[i].x).toBeLessThanOrEqual(seats[i + 1].x);
    }
    seats.forEach((seat, i) => {
      const mirror = seats[seats.length - 1 - i];
      expect(seat.x + mirror.x).toBe(0);
      expect(seat.y).toBe(mirror.y);
    });
  });

  it("places two opponents at the top-left and top-right", () => {
    expect(getPolygonSeatPositions(2)).toEqual([
      { x: -320, y: -120 },
      { x: 320, y: -120 },
    ]);
  });

  it("places three opponents as a triangle (left, top, right)", () => {
    expect(getPolygonSeatPositions(3)).toEqual([
      { x: -350, y: 0 },
      { x: 0, y: -260 },
      { x: 350, y: 0 },
    ]);
  });

  it.each([0, 1, 8, -1, 2.5])("returns no seats for an unsupported count (%s)", (n) => {
    expect(getPolygonSeatPositions(n)).toEqual([]);
  });

  it("returns a fresh array on every call", () => {
    const a = getPolygonSeatPositions(4);
    a[0].x = 0;
    expect(getPolygonSeatPositions(4)[0]).toEqual({ x: -390, y: 40 });
  });
});
