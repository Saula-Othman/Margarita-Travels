import { Component, computed, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TndPipe } from '../../../shared/pipes/tnd.pipe';
import { STOPS } from '../../../shared/ui/places';
import { Scene } from '../../../shared/ui/scene';
import { Destination } from '../cataloge.models';

/** Printed travel poster of a destination. Opens its offers. */
@Component({
  selector: 'app-poster',
  imports: [RouterLink, Scene, TndPipe],
  template: `
    <a routerLink="/offers" [queryParams]="{ destinationId: destination().id }">
      <span class="paper">
        <span class="art">
          <app-scene [city]="destination().city" />
          <span class="title">
            @if (hour(); as h) {
              <span class="hour">{{ h }}</span>
            }
            <strong>{{ destination().city }}</strong>
          </span>
        </span>
        <span class="foot">{{ destination().country }}</span>
      </span>
      <span class="sticker">
        <span>from</span>
        <strong>{{ from() | tnd }}</strong>
        <span>{{ count() }} {{ count() === 1 ? 'offer' : 'offers' }}</span>
      </span>
    </a>
  `,
  styles: `
    :host {
      display: block;
    }
    a {
      position: relative;
      display: block;
      border-radius: var(--r-poster);
      color: inherit;
      text-decoration: none;
    }
    .paper {
      display: block;
      padding: 0.5rem 0.5rem 0;
      border-radius: var(--r-poster);
      background: var(--white);
      box-shadow:
        0 1px 2px rgb(7 38 59 / 18%),
        0 10px 22px rgb(7 38 59 / 12%);
      transition:
        transform 0.5s var(--ease),
        box-shadow 0.5s var(--ease);
    }
    a:hover .paper {
      box-shadow:
        0 2px 3px rgb(7 38 59 / 18%),
        0 22px 34px rgb(7 38 59 / 20%);
      transform: translateY(-6px) rotate(-0.8deg);
    }
    .art {
      position: relative;
      display: block;
      aspect-ratio: 4 / 5;
      overflow: hidden;
      container-type: inline-size;
    }
    .title {
      position: absolute;
      inset: 6cqw 6cqw auto;
      display: grid;
      gap: 2cqw;
      justify-items: start;
      color: var(--white);
    }
    .title strong {
      font-family: var(--font-display);
      font-size: 19cqw;
      font-style: italic;
      font-weight: 900;
      line-height: 0.95;
    }
    .hour {
      padding: 0.3em 0.5em 0.25em;
      border-radius: 0.35em;
      background: rgb(4 16 38 / 40%);
      font: 600 5.6cqw/1 var(--font-body);
      font-variant-numeric: tabular-nums;
    }
    .foot {
      display: block;
      padding: 0.625rem 0.25rem 0.75rem;
      font-weight: 600;
    }
    a > .sticker {
      position: absolute;
      right: -0.375rem;
      bottom: 0.75rem;
      transition: transform 0.5s var(--spring);
    }
    a:hover > .sticker {
      transform: translateY(-6px) rotate(5deg) scale(1.06);
    }
  `,
})
export class Poster {
  readonly destination = input.required<Destination>();
  readonly count = input.required<number>();
  readonly from = input.required<number>();
  /** Best hour of the city, for the eight cities of the home page. */
  protected readonly hour = computed(
    () => STOPS.find((s) => s.city === this.destination().city)?.hour,
  );
}
