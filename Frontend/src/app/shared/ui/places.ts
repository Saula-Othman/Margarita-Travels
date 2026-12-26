import { Fruit } from './citrus';

/** Everything the pictures need to know about a city. The drawings are in public/scenes/<scene>-far|mid|near.svg */
export interface Place {
  city: string;
  scene: string;
  /** Sky from top to horizon. The top is always dark enough for white text. */
  sky: [string, string, string];
  /** Light around the sun. */
  glow: string;
  fruit: Fruit;
  /** Where the sun is on a card, in percent. */
  sun: [number, number];
}

/** One stop of the day on the home page. */
export interface Stop extends Place {
  hour: string;
  /** Completed by the name of the city: "Swim at noon in" Djerba. */
  verb: string;
  /** Color of the giant name. */
  tint: string;
  /** Width of the name in em (Sansita 900 italic), so it always fits the screen. */
  em: number;
}

/** From sunrise to night: Istanbul wakes up first, Dubai goes to bed last. */
export const STOPS: Stop[] = [
  {
    city: 'Istanbul',
    scene: 'istanbul',
    hour: '06:00',
    verb: 'Wake up in',
    sky: ['#274c8e', '#7c7fc0', '#ffc9ae'],
    glow: '#ffafa3',
    fruit: 'grapefruit',
    sun: [24, 50],
    tint: '#fff6ef',
    em: 3.992,
  },
  {
    city: 'Zermatt',
    scene: 'zermatt',
    hour: '08:30',
    verb: 'Ski before lunch in',
    sky: ['#1a6fb5', '#4297d2', '#d6eff8'],
    glow: '#ffffff',
    fruit: 'lemon',
    sun: [28, 38],
    tint: '#ffffff',
    em: 3.874,
  },
  {
    city: 'Djerba',
    scene: 'djerba',
    hour: '12:00',
    verb: 'Swim at noon in',
    sky: ['#0a6cbd', '#1f93d8', '#a9e6f5'],
    glow: '#ffffff',
    fruit: 'lemon',
    sun: [30, 34],
    tint: '#ffe94a',
    em: 3.31,
  },
  {
    city: 'Rome',
    scene: 'rome',
    hour: '15:00',
    verb: 'Share a gelato in',
    sky: ['#b94a27', '#cf6e30', '#facb85'],
    glow: '#ffe9b8',
    fruit: 'orange',
    sun: [74, 34],
    tint: '#fff3cf',
    em: 2.754,
  },
  {
    city: 'Tozeur',
    scene: 'tozeur',
    hour: '17:30',
    verb: 'Watch the sunset in',
    sky: ['#6e1d4c', '#c43c40', '#ffa552'],
    glow: '#ffc27a',
    fruit: 'blood',
    sun: [74, 46],
    tint: '#ffe3a8',
    em: 3.292,
  },
  {
    city: 'Santorini',
    scene: 'santorini',
    hour: '19:00',
    verb: 'Have dinner in',
    sky: ['#2a2666', '#7c3e8c', '#ff9c93'],
    glow: '#ffc0c8',
    fruit: 'rose',
    sun: [76, 57],
    tint: '#ffe3e6',
    em: 4.613,
  },
  {
    city: 'Paris',
    scene: 'paris',
    hour: '21:00',
    verb: 'Walk along the Seine in',
    sky: ['#0c1b45', '#23397a', '#8e6fa8'],
    glow: '#bfd0ff',
    fruit: 'lime',
    sun: [26, 34],
    tint: '#f3f5ff',
    em: 2.649,
  },
  {
    city: 'Dubai',
    scene: 'dubai',
    hour: '23:30',
    verb: 'Stay up late in',
    sky: ['#060e2a', '#12235a', '#1f5a86'],
    glow: '#a7e0ff',
    fruit: 'lime',
    sun: [74, 30],
    tint: '#ddf86a',
    em: 2.913,
  },
];

/** Any other city gets the island, at one of four hours. */
const ANYWHERE: Omit<Place, 'city'>[] = [
  { ...STOPS[2], scene: 'anywhere', sun: [70, 34] },
  { ...STOPS[4], scene: 'anywhere', sun: [70, 40] },
  { ...STOPS[0], scene: 'anywhere', sun: [70, 44] },
  { ...STOPS[7], scene: 'anywhere', sun: [70, 32] },
];

export function placeFor(city: string): Place {
  const key = city.trim().toLowerCase();
  const known = STOPS.find((s) => s.city.toLowerCase() === key);
  if (known) return known;
  const sum = [...key].reduce((total, letter) => total + letter.charCodeAt(0), 0);
  return { ...ANYWHERE[sum % ANYWHERE.length], city };
}

/** The stop that fits an hour of the day (0 to 23.99). */
export function stopAt(hour: number): number {
  const starts = [5, 7.5, 10.5, 14, 16.75, 18.5, 20, 22.5];
  let found = STOPS.length - 1;
  starts.forEach((start, i) => {
    if (hour >= start) found = i;
  });
  return hour < starts[0] ? STOPS.length - 1 : found;
}

/** Hour in Tunis right now, as a number: 21.5 means 21:30. */
export function tunisHour(now = new Date()): number {
  const [h, m] = tunisTime(now).split(':').map(Number);
  return h + m / 60;
}

/** Time in Tunis right now: "21:30". */
export function tunisTime(now = new Date()): string {
  return new Intl.DateTimeFormat('en-GB', {
    hour: '2-digit',
    minute: '2-digit',
    timeZone: 'Africa/Tunis',
  }).format(now);
}
