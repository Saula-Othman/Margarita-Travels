import { Component, computed, input } from '@angular/core';
import { Citrus } from './citrus';
import { placeFor } from './places';

/** Name of the drawing used for a city. */
export function sceneFor(city: string): string {
  return placeFor(city).scene;
}

/** The sky is dark at the top in every scene: put white text on it. Kept for the pages that ask. */
export function sceneIsDark(_city: string): boolean {
  return true;
}

/**
 * Picture of a destination: sky, citrus sun and three layers that move apart when you point at them.
 * It fills its parent: give the parent position: relative and a size. To use a real photo instead, pass [photo]="url".
 */
@Component({
  selector: 'app-scene',
  imports: [Citrus],
  template: `
    @if (photo(); as url) {
      <img class="photo" [src]="url" alt="" loading="lazy" />
    } @else {
      <span class="halo"></span>
      <app-citrus class="sun" [fruit]="place().fruit" />
      @for (layer of layers; track layer) {
        <img
          [class]="layer"
          [src]="'scenes/' + place().scene + '-' + layer + '.svg'"
          width="1600"
          height="900"
          alt=""
          loading="lazy"
          decoding="async"
        />
      }
    }
  `,
  styleUrl: './scene.scss',
  host: {
    '[style.--s0]': 'place().sky[0]',
    '[style.--s1]': 'place().sky[1]',
    '[style.--s2]': 'place().sky[2]',
    '[style.--glow]': 'place().glow',
    '[style.--x]': "place().sun[0] + '%'",
    '[style.--y]': "place().sun[1] + '%'",
  },
})
export class Scene {
  readonly city = input.required<string>();
  readonly photo = input<string>();
  protected readonly place = computed(() => placeFor(this.city()));
  protected readonly layers = ['far', 'mid', 'near'] as const;
}
