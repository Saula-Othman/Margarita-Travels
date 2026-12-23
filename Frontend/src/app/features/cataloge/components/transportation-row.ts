import { DatePipe } from '@angular/common';
import { Component, computed, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TndPipe } from '../../../shared/pipes/tnd.pipe';
import { Icon } from '../../../shared/ui/icon';
import { TRANSPORT_MODES, Transportation } from '../cataloge.models';
import { SeatsLeft } from './seats-left';

/** One trip, drawn like a ticket: the route on the left, the price on the stub. */
@Component({
  selector: 'app-transportation-row',
  imports: [DatePipe, RouterLink, Icon, SeatsLeft, TndPipe],
  template: `
    <article class="ticket">
      <div class="route">
        <div>
          <span class="time">{{ trip().departureTime | date: 'HH:mm' }}</span>
          <strong>{{ trip().departureDestination.city }}</strong>
          <span class="small muted">{{ trip().departureTime | date: 'EEE d MMM' }}</span>
        </div>
        <div class="line">
          <app-icon [name]="mode().icon" [size]="24" />
          <span class="small muted">{{ duration() }}</span>
        </div>
        <div class="end">
          <span class="time">{{ trip().arrivalTime | date: 'HH:mm' }}</span>
          <strong>{{ trip().arrivalDestination.city }}</strong>
          <span class="small muted">{{ trip().arrivalTime | date: 'EEE d MMM' }}</span>
        </div>
        <p class="company small muted">{{ mode().label }} with {{ trip().company }}</p>
      </div>
      <div class="stub">
        <span class="price">{{ trip().price | tnd }}</span>
        <app-seats-left [seats]="trip().availableSeats" />
        <a
          routerLink="/offers"
          [queryParams]="{ destinationId: trip().arrivalDestination.id }"
          class="small"
        >
          Offers in {{ trip().arrivalDestination.city }}
        </a>
      </div>
    </article>
  `,
  styleUrl: './transportation-row.scss',
})
export class TransportationRow {
  readonly trip = input.required<Transportation>();
  protected readonly mode = computed(() =>
    TRANSPORT_MODES.find((m) => m.value === this.trip().mode)!,
  );
  protected readonly duration = computed(() => {
    const minutes =
      (Date.parse(this.trip().arrivalTime) - Date.parse(this.trip().departureTime)) / 60_000;
    const hours = Math.floor(minutes / 60);
    return hours ? `${hours} h ${minutes % 60 ? (minutes % 60) + ' min' : ''}` : `${minutes} min`;
  });
}
