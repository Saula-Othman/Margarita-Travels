import { Component, computed, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TndPipe } from '../../../shared/pipes/tnd.pipe';
import { Scene, sceneIsDark } from '../../../shared/ui/scene';
import { Destination } from '../cataloge.models';

/** Travel poster of a destination. Opens its offers. */
@Component({
  selector: 'app-poster',
  imports: [RouterLink, Scene, TndPipe],
  template: `
    <a routerLink="/offers" [queryParams]="{ destinationId: destination().id }">
      <span class="art" [class.dark]="dark()">
        <app-scene [city]="destination().city" />
        <span class="title">
          <strong>{{ destination().city }}</strong>
          <span>{{ destination().country }}</span>
        </span>
      </span>
      <span class="info">
        {{ count() }} {{ count() === 1 ? 'offer' : 'offers' }} from
        <span class="price">{{ from() | tnd }}</span>
      </span>
    </a>
  `,
  styles: `
    a {
      display: block;
      color: inherit;
      text-decoration: none;
    }
    .art {
      position: relative;
      display: block;
      aspect-ratio: 4 / 5;
      overflow: hidden;
      border-radius: var(--r-poster);
    }
    .title {
      position: absolute;
      inset: clamp(0.75rem, 1.4vw, 1.125rem) clamp(0.75rem, 1.4vw, 1.125rem) auto;
      display: grid;
      line-height: 1.2;
    }
    .dark .title {
      color: var(--white);
    }
    strong {
      font-family: var(--font-display);
      font-size: clamp(1.375rem, 0.9rem + 1.6vw, 2.125rem);
      font-weight: 600;
      letter-spacing: -0.03em;
      line-height: 1.05;
    }
    .info {
      display: block;
      margin-top: 0.625rem;
    }
    a:hover .info {
      text-decoration: underline;
      text-underline-offset: 0.2em;
    }
  `,
})
export class Poster {
  readonly destination = input.required<Destination>();
  readonly count = input.required<number>();
  readonly from = input.required<number>();
  protected readonly dark = computed(() => sceneIsDark(this.destination().city));
}
