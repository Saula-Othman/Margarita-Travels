import { STOPS } from '../../shared/ui/places';

/**
 * Path of the sun and of the moon. Each one crosses the sky from left to right:
 * the sun carries stops 0 to 5 (sunrise to sunset), the moon carries stops 6 and 7.
 * [time, x]: x in percent of the width.
 */
const DAY: [number, number][] = [
  [-0.5, 1],
  [0, 8],
  [1, 23],
  [2, 54],
  [3, 68],
  [4, 81],
  [5, 91],
  [5.5, 99],
];
const NIGHT: [number, number][] = [
  [5.5, 1],
  [6, 12.5],
  [7, 50],
  [7.5, 99],
];

/** Keeps the time between -0.5 (before sunrise) and 7.5 (end of the night). */
export function wrap(t: number): number {
  return ((((t + 0.5) % 8) + 8) % 8) - 0.5;
}

export function isNight(t: number): boolean {
  return wrap(t) >= 5.5;
}

function between(keys: [number, number][], value: number, from: 0 | 1, to: 0 | 1): number {
  const i = Math.max(
    1,
    keys.findIndex((k) => value <= k[from]),
  );
  const a = keys[i - 1];
  const b = keys[i];
  return a[to] + ((value - a[from]) / (b[from] - a[from])) * (b[to] - a[to]);
}

/** Horizontal place of the sun or the moon at a time. */
export function positionAt(t: number): number {
  const time = wrap(t);
  return between(isNight(time) ? NIGHT : DAY, time, 0, 1);
}
/** The other way round: the time for a place in the sky. */
positionAt.back = (x: number, night: boolean): number => {
  const t = between(night ? NIGHT : DAY, x, 1, 0);
  // never touch the edge: 5.5 belongs to the night
  return night ? Math.min(7.499, Math.max(5.5, t)) : Math.min(5.499, Math.max(-0.5, t));
};

/** Height in percent of the picture: high at the middle, on the horizon at both ends, then below. */
export function heightAt(x: number): number {
  const u = Math.abs(x - 50) / 42;
  return u <= 1 ? 17 + 40 * u * u : 57 + (u - 1) * 230;
}

const MINUTES = STOPS.map((s) => {
  const [h, m] = s.hour.split(':').map(Number);
  return h * 60 + m;
});

/** Time to write next to the city: it runs while the sun moves. */
export function timeAt(t: number): string {
  const time = wrap(t) + 8;
  const i = Math.floor(time);
  const a = MINUTES[i % 8];
  let b = MINUTES[(i + 1) % 8];
  if (b < a) b += 1440;
  const minutes = Math.round((a + (b - a) * (time - i)) / 5) * 5;
  const two = (n: number) => String(n).padStart(2, '0');
  return `${two(Math.floor(minutes / 60) % 24)}:${two(minutes % 60)}`;
}

/** Color between two colors. */
export function mix(a: string, b: string, f: number): string {
  if (f <= 0 || a === b) return a;
  const rgb = (hex: string) => [1, 3, 5].map((i) => parseInt(hex.slice(i, i + 2), 16));
  const to = rgb(b);
  return `rgb(${rgb(a)
    .map((v, i) => Math.round(v + (to[i] - v) * f))
    .join(' ')})`;
}
