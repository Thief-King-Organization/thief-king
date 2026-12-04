import { describe, expect, it } from 'vitest';
import indexCss from '../index.css?raw';

// jsdom cannot measure layout, so these pin the CSS rules the responsive layout relies on.

const pxValues = (name: string): number[] =>
  [...indexCss.matchAll(new RegExp(`${name}:\\s*(\\d+(?:\\.\\d+)?)px`, 'g'))].map((m) => Number(m[1]));

describe('responsive layout tokens (index.css)', () => {
  it.each(['--tk-btn-height', '--tk-icon-btn'])('%s never drops below a 44px touch target', (name) => {
    const values = pxValues(name);
    expect(values.length).toBeGreaterThan(0);
    for (const value of values) expect(value).toBeGreaterThanOrEqual(44);
  });

  it('#root fills the body width so page width caps can apply', () => {
    expect(indexCss).toMatch(/#root\s*\{[^}]*\bwidth:\s*100%/);
  });
});
