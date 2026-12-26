import { Component, computed, effect, inject, input } from '@angular/core';
import { Citrus } from './citrus';
import { Drawings } from './drawings';
import { STOPS, placeFor } from './places';

/**
 * Big picture of a city where things move: boats, camels, cable cars... Use one per page, for the top of the page.
 * In lists, use <app-scene>: it is lighter. Like <app-scene>, it fills its parent (position: relative and a size).
 * [name] writes the city in giant letters behind the buildings.
 */
@Component({
  selector: 'app-live-scene',
  imports: [Citrus],
  template: `
    @for (p of [place()]; track p.scene + p.city) {
      @let art = drawings.all()[p.scene];
      <div class="sky alive" animate.enter="come" animate.leave="go" [style]="sky()">
        <span class="halo"></span>
        <app-citrus class="sun" [fruit]="p.fruit" />
        <div class="layer" [innerHTML]="art?.[0]"></div>
        @if (name()) {
          <span class="name" aria-hidden="true" [style.color]="tint()">{{ p.city }}</span>
        }
        <div class="layer" [innerHTML]="art?.[1]"></div>
        <div class="layer" [innerHTML]="art?.[2]"></div>
      </div>
    }
  `,
  styleUrl: './live-scene.scss',
})
export class LiveScene {
  readonly city = input.required<string>();
  readonly name = input(false);
  protected readonly drawings = inject(Drawings);
  protected readonly place = computed(() => placeFor(this.city()));
  private readonly stop = computed(() => STOPS.find((s) => s.city === this.place().city));
  protected readonly tint = computed(() => this.stop()?.tint ?? '#ffffff');
  protected readonly sky = computed(() => {
    const p = this.place();
    return {
      '--s0': p.sky[0],
      '--s1': p.sky[1],
      '--s2': p.sky[2],
      '--glow': p.glow,
      '--x': `${p.sun[0]}%`,
      '--y': `${p.sun[1]}%`,
      '--em': this.stop()?.em ?? p.city.length * 0.52 + 0.3,
    };
  });

  constructor() {
    effect(() => this.drawings.load(this.place().scene));
  }
}
