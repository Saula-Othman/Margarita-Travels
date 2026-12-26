import { Component, computed, input } from '@angular/core';

export type Fruit = 'grapefruit' | 'lemon' | 'orange' | 'blood' | 'rose' | 'lime';

/** Colors of each fruit: peel, white skin, flesh, drops of juice. */
export const FRUITS: Record<Fruit, [string, string, string, string]> = {
  grapefruit: ['#ff9f6b', '#fff1e6', '#ff6b66', '#ffc2b0'],
  lemon: ['#ffc928', '#fffbe0', '#ffdd3c', '#fff6b0'],
  orange: ['#ff8a1f', '#fff3dc', '#ffa92e', '#ffe0a0'],
  blood: ['#ff7a2e', '#ffe9d2', '#d9263f', '#ff8a7a'],
  rose: ['#ffa25c', '#fff0e4', '#ff6f8a', '#ffc4c4'],
  lime: ['#9ccb34', '#faffe6', '#cbea62', '#f3ffc0'],
};

/** The ten segments of the slice, clockwise from the top. */
export const SEGMENTS: string[] = [
  'M-19.7 -68.2Q-22.9 -78.2 -13.8 -78.8A80 80 0 0 1 13.8 -78.8Q22.9 -78.2 19.7 -68.2L4.6 -21.5Q0 -13 -4.6 -21.5z',
  'M24.1 -66.8Q27.4 -76.8 35.2 -71.8A80 80 0 0 1 57.5 -55.7Q64.5 -49.8 56.1 -43.6L16.3 -14.7Q7.6 -10.5 8.9 -20.1z',
  'M58.8 -39.9Q67.3 -46 70.7 -37.4A80 80 0 0 1 79.2 -11.3Q81.5 -2.3 71 -2.3L21.9 -2.3Q12.4 -4 19.1 -11z',
  'M71 2.3Q81.5 2.3 79.2 11.3A80 80 0 0 1 70.7 37.4Q67.3 46 58.8 39.9L19.1 11Q12.4 4 21.9 2.3z',
  'M56.1 43.6Q64.5 49.8 57.5 55.7A80 80 0 0 1 35.2 71.8Q27.4 76.8 24.1 66.8L8.9 20.1Q7.6 10.5 16.3 14.7z',
  'M19.7 68.2Q22.9 78.2 13.8 78.8A80 80 0 0 1 -13.8 78.8Q-22.9 78.2 -19.7 68.2L-4.6 21.5Q0 13 4.6 21.5z',
  'M-24.1 66.8Q-27.4 76.8 -35.2 71.8A80 80 0 0 1 -57.5 55.7Q-64.5 49.8 -56.1 43.6L-16.3 14.7Q-7.6 10.5 -8.9 20.1z',
  'M-58.8 39.9Q-67.3 46 -70.7 37.4A80 80 0 0 1 -79.2 11.3Q-81.5 2.3 -71 2.3L-21.9 2.3Q-12.4 4 -19.1 11z',
  'M-71 -2.3Q-81.5 -2.3 -79.2 -11.3A80 80 0 0 1 -70.7 -37.4Q-67.3 -46 -58.8 -39.9L-19.1 -11Q-12.4 -4 -21.9 -2.3z',
  'M-56.1 -43.6Q-64.5 -49.8 -57.5 -55.7A80 80 0 0 1 -35.2 -71.8Q-27.4 -76.8 -24.1 -66.8L-8.9 -20.1Q-7.6 -10.5 -16.3 -14.7z',
];
const JUICE =
  'M-7.8 -59.5L-9.6 -73.4M3.3 -65.9L3.9 -77.9M7.5 -49.4L9.3 -61.3M-1.3 -42L-1.6 -54M28.7 -52.7L35.4 -65M41.4 -51.4L48.9 -60.7M35.1 -35.6L43.5 -44.1M23.7 -34.7L30.4 -44.6M54.2 -25.8L66.8 -31.8M63.7 -17.2L75.3 -20.4M49.3 -8.2L61.2 -10.1M39.5 -14.2L50.8 -18.2M59 11L72.7 13.6M61.7 23.5L72.9 27.8M44.7 22.4L55.4 27.8M40.3 11.8L51.8 15.1M41.3 43.6L50.9 53.7M36.1 55.3L42.6 65.3M23 44.4L28.5 55M25.7 33.2L33 42.7M7.8 59.5L9.6 73.4M-3.3 65.9L-3.9 77.9M-7.5 49.4L-9.3 61.3M1.3 42L1.6 54M-28.7 52.7L-35.4 65M-41.4 51.4L-48.9 60.7M-35.1 35.6L-43.5 44.1M-23.7 34.7L-30.4 44.6M-54.2 25.8L-66.8 31.8M-63.7 17.2L-75.3 20.4M-49.3 8.2L-61.2 10.1M-39.5 14.2L-50.8 18.2M-59 -11L-72.7 -13.6M-61.7 -23.5L-72.9 -27.8M-44.7 -22.4L-55.4 -27.8M-40.3 -11.8L-51.8 -15.1M-41.3 -43.6L-50.9 -53.7M-36.1 -55.3L-42.6 -65.3M-23 -44.4L-28.5 -55M-25.7 -33.2L-33 -42.7';

/**
 * A slice of citrus: the sun, the moon and the sign of Margarita.
 * [fruit] picks the colors. Without it, the slice reads --peel, --pith, --flesh and --juice from its parent.
 * [filled] = number of segments full of juice (0 to 10), used as a gauge.
 */
@Component({
  selector: 'app-citrus',
  template: `
    <svg viewBox="-100 -100 200 200" aria-hidden="true">
      <circle r="98" class="peel" />
      <circle r="90" class="pith" />
      @for (d of segments; track $index) {
        <path [attr.d]="d" class="flesh" [class.empty]="$index >= filled()" [style.--i]="$index" />
      }
      <path [attr.d]="juice" class="juice" />
    </svg>
  `,
  styles: `
    :host {
      display: block;
      aspect-ratio: 1;
    }
    svg {
      width: 100%;
      height: 100%;
      overflow: visible;
    }
    .peel {
      fill: var(--peel, #ff8a1f);
    }
    .pith {
      fill: var(--pith, #fff3dc);
    }
    .flesh {
      fill: var(--flesh, #ffa92e);
      transition: opacity 0.4s calc(var(--i) * 70ms + 0.2s);
    }
    .empty {
      opacity: 0.2;
    }
    .juice {
      fill: none;
      stroke: var(--juice, #ffe0a0);
      stroke-width: 3.2;
      stroke-linecap: round;
      opacity: 0.55;
    }
  `,
  host: {
    '[style.--peel]': 'colors()?.[0]',
    '[style.--pith]': 'colors()?.[1]',
    '[style.--flesh]': 'colors()?.[2]',
    '[style.--juice]': 'colors()?.[3]',
  },
})
export class Citrus {
  readonly fruit = input<Fruit>();
  readonly filled = input(10);
  protected readonly segments = SEGMENTS;
  protected readonly juice = JUICE;
  protected readonly colors = computed(() => {
    const fruit = this.fruit();
    return fruit && FRUITS[fruit];
  });
}
