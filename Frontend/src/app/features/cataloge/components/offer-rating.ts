import { DecimalPipe } from '@angular/common';
import { Component, computed, input } from '@angular/core';
import { Icon } from '../../../shared/ui/icon';
import { Offer } from '../cataloge.models';

/** "4.6 (12 reviews), booked 30 times". Shows nothing for a new offer. */
@Component({
  selector: 'app-offer-rating',
  imports: [DecimalPipe, Icon],
  template: `
    @if (offer().averageRating; as average) {
      <span class="rating">
        <app-icon name="star" [size]="16" />
        <span class="sr-only">Rated</span>
        <strong>{{ average | number: '1.1-1' }}</strong>
        <span class="muted">({{ reviews() }})</span>
      </span>
    }
    @if (offer().bookingCount; as count) {
      <span class="muted">Booked {{ count === 1 ? 'once' : count + ' times' }}</span>
    }
  `,
  styles: `
    :host {
      display: flex;
      flex-wrap: wrap;
      gap: 0.125rem 0.875rem;
      font-size: var(--text-sm);
    }
    :host:empty {
      display: none;
    }
    .rating {
      display: inline-flex;
      align-items: center;
      gap: 0.3rem;
    }
    app-icon {
      color: var(--sun);
    }
    app-icon ::ng-deep svg {
      fill: currentColor;
    }
  `,
})
export class OfferRating {
  readonly offer = input.required<Offer>();
  protected readonly reviews = computed(() => {
    const count = this.offer().reviewCount;
    return count === 1 ? '1 review' : `${count} reviews`;
  });
}
