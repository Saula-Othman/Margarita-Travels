import { Component, computed, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TndPipe } from '../../../shared/pipes/tnd.pipe';
import { Icon } from '../../../shared/ui/icon';
import { Scene } from '../../../shared/ui/scene';
import { OFFER_TYPES, Offer, placeOf } from '../cataloge.models';
import { OfferRating } from './offer-rating';
import { SeatsLeft } from './seats-left';

@Component({
  selector: 'app-offer-card',
  imports: [RouterLink, Icon, OfferRating, Scene, SeatsLeft, TndPipe],
  template: `
    <article>
      <div class="art" [style.view-transition-name]="'offer-art-' + offer().id">
        <app-scene [city]="offer().destination.city" />
      </div>
      @if (offer().availableSeats > 0 && offer().availableSeats <= 5) {
        <span class="sticker sticker-guava" aria-hidden="true">
          <span>only</span><strong>{{ offer().availableSeats }} left</strong>
        </span>
      }
      <div class="body">
        <h3>
          <a [routerLink]="['/offers', offer().id]">{{ offer().title }}</a>
        </h3>
        <p class="muted with-icon">
          <app-icon [name]="type().icon" [size]="18" />{{ type().label }} {{ place() }}
        </p>
        <app-offer-rating [offer]="offer()" />
        <div class="foot">
          <span class="price">{{ offer().price | tnd }}</span>
          <app-seats-left [seats]="offer().availableSeats" />
        </div>
      </div>
    </article>
  `,
  styles: `
    :host {
      display: block;
    }
    /* opening an offer: only the picture travels. Sorting the list: the whole card does. */
    :host-context(.reshuffle) {
      view-transition-name: var(--card);

      .art {
        view-transition-name: none !important;
      }
    }
    article {
      position: relative;
      display: flex;
      flex-direction: column;
      height: 100%;
      overflow: hidden;
      border-radius: var(--r-panel);
      background: var(--white);
      box-shadow: 0 0 0 1px var(--line);
      transition: box-shadow var(--base);
    }
    article:hover {
      box-shadow:
        0 0 0 1px var(--line),
        0 18px 32px rgb(7 38 59 / 14%);
    }
    .art {
      position: relative;
      aspect-ratio: 16 / 10;
      overflow: hidden;
    }
    .sticker {
      position: absolute;
      top: 0.75rem;
      right: 0.75rem;
      min-width: 5.5rem;
    }
    .body {
      display: flex;
      flex: 1;
      flex-direction: column;
      gap: 0.375rem;
      padding: 1rem 1.125rem 1.125rem;
    }
    a {
      color: inherit;
      text-decoration: none;
    }
    /* the whole card opens the offer */
    a::after {
      content: '';
      position: absolute;
      inset: 0;
    }
    article:hover a {
      text-decoration: underline;
      text-underline-offset: 0.15em;
    }
    article:has(a:focus-visible) {
      outline: 3px solid var(--sea);
      outline-offset: 2px;
    }
    a:focus-visible {
      outline: none;
    }
    .foot {
      display: flex;
      align-items: baseline;
      justify-content: space-between;
      gap: 0.5rem;
      margin-top: auto;
      padding-top: 0.75rem;
    }
    .price {
      font-size: var(--text-xl);
    }
  `,
  host: { '[style.--card]': "'offer-' + offer().id" },
})
export class OfferCard {
  readonly offer = input.required<Offer>();
  protected readonly type = computed(() => OFFER_TYPES.find((t) => t.value === this.offer().type)!);
  protected readonly place = computed(() =>
    placeOf(this.offer().type, this.offer().destination.city),
  );
}
