import { Component, computed, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TndPipe } from '../../../shared/pipes/tnd.pipe';
import { Icon } from '../../../shared/ui/icon';
import { Scene } from '../../../shared/ui/scene';
import { OFFER_TYPES, Offer, placeOf } from '../cataloge.models';
import { SeatsLeft } from './seats-left';

@Component({
  selector: 'app-offer-card',
  imports: [RouterLink, Icon, Scene, SeatsLeft, TndPipe],
  template: `
    <article>
      <div class="art"><app-scene [city]="offer().destination.city" /></div>
      <div class="body">
        <h3>
          <a [routerLink]="['/offers', offer().id]">{{ offer().title }}</a>
        </h3>
        <p class="muted with-icon">
          <app-icon [name]="type().icon" [size]="18" />{{ type().label }} {{ place() }}
        </p>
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
    article {
      position: relative;
      display: flex;
      flex-direction: column;
      height: 100%;
      overflow: hidden;
      border: 1px solid var(--line);
      border-radius: var(--r-panel);
      background: var(--white);
    }
    .art {
      position: relative;
      aspect-ratio: 16 / 10;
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
      outline: 3px solid var(--sky);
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
})
export class OfferCard {
  readonly offer = input.required<Offer>();
  protected readonly type = computed(() => OFFER_TYPES.find((t) => t.value === this.offer().type)!);
  protected readonly place = computed(() =>
    placeOf(this.offer().type, this.offer().destination.city),
  );
}
