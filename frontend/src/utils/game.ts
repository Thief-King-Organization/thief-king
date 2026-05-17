export type SeatPosition = {
  x: number;
  y: number;
};

export function getPolygonSeatPositions(totalOpponents: number): SeatPosition[] {
  switch (totalOpponents) {
    case 2:
      // Two vertices: top-left / top-right
      return [
        { x: -320, y: -120 },
        { x: 320, y: -120 },
      ];

    case 3:
      // Triangle: left, top, right
      return [
        { x: -350, y: 0 },
        { x: 0, y: -260 },
        { x: 350, y: 0 },
      ];

    case 4:
      // Trapezoid: two sides, two top
      return [
        { x: -390, y: 40 },
        { x: -160, y: -240 },
        { x: 160, y: -240 },
        { x: 390, y: 40 },
      ];

    case 5:
      // Open pentagon
      return [
        { x: -360, y: 140 },
        { x: -360, y: -180 },
        { x: 0, y: -280 },
        { x: 360, y: -180 },
        { x: 360, y: 140 },
      ];

    case 6:
      // Open hexagon
      return [
        { x: -360, y: 90 },
        { x: -260, y: -20 },
        { x: -110, y: -230 },
        { x: 110, y: -230 },
        { x: 260, y: -20 },
        { x: 360, y: 90 },
      ];

    case 7:
      // Open heptagon
      return [
        { x: -370, y: 110 },
        { x: -280, y: 20 },
        { x: -170, y: -140 },
        { x: 0, y: -285 },
        { x: 170, y: -140 },
        { x: 280, y: 20 },
        { x: 370, y: 110 },
      ];

    default:
      return [];
  }
}