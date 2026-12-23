import { Component } from '@angular/core';

/** Sidi Bou Said above the gulf of Tunis, with the two peaks of Boukornine behind the sea. */
@Component({
  selector: 'app-hero-scene',
  templateUrl: './hero-scene.html',
  styles: `
    :host,
    svg {
      display: block;
      width: 100%;
      height: 100%;
    }
  `,
})
export class HeroScene {
  protected readonly steps = [0, 1, 2, 3, 4, 5, 6];
}
