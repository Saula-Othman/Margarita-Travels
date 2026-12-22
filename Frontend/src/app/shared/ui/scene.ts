import { Component, computed, input } from '@angular/core';

export type SceneName =
  'mosques' | 'peaks' | 'island' | 'arches' | 'dunes' | 'cliffs' | 'tower' | 'skyline';

/** Scene and text color for each city. A city that is not listed gets one of the scenes automatically. */
const BY_CITY: Record<string, SceneName> = {
  istanbul: 'mosques',
  zermatt: 'peaks',
  djerba: 'island',
  tunis: 'island',
  rome: 'arches',
  tozeur: 'dunes',
  santorini: 'cliffs',
  paris: 'tower',
  dubai: 'skyline',
};
const ALL: SceneName[] = [
  'island',
  'skyline',
  'peaks',
  'mosques',
  'arches',
  'dunes',
  'cliffs',
  'tower',
];
/** Scenes with a dark sky need white text on top. */
const DARK: SceneName[] = ['tower', 'skyline', 'dunes'];

export function sceneFor(city: string): SceneName {
  const key = city.trim().toLowerCase();
  const sum = [...key].reduce((total, letter) => total + letter.charCodeAt(0), 0);
  return BY_CITY[key] ?? ALL[sum % ALL.length];
}

export function sceneIsDark(city: string): boolean {
  return DARK.includes(sceneFor(city));
}

/**
 * Flat illustration of a destination, like a printed travel poster. Each scene has its own hour of the day.
 * It fills its parent: give the parent position: relative and a size. To use a real photo instead, pass [photo]="url".
 */
@Component({
  selector: 'app-scene',

  templateUrl: './scene.html',
  styles: `
    /* fills its parent, which needs position: relative and a size */
    :host {
      position: absolute;
      inset: 0;
      display: block;
      overflow: hidden;
    }
    svg,
    img {
      width: 100%;
      height: 100%;
      object-fit: cover;
    }
  `,
})
export class Scene {
  readonly city = input.required<string>();
  readonly photo = input<string>();
  protected readonly scene = computed(() => sceneFor(this.city()));

  protected readonly arches = [0, 1, 2, 3, 4, 5, 6];
  protected readonly windows = Array.from({ length: 46 }, (_, i) => ({
    x: 14 + ((i * 67) % 372),
    y: 436 + ((i * 29) % 56),
  }));
  protected readonly lights = Array.from({ length: 70 }, (_, i) => ({
    c: i % 5,
    r: Math.floor(i / 5),
  })).filter((l) => (l.c * 7 + l.r * 5) % 3 !== 0);
  protected readonly stars = Array.from({ length: 34 }, (_, i) => ({
    x: (i * i * 37 + i * 61) % 400,
    y: 14 + ((i * i * 23 + i * 97) % 236),
  }));
}
