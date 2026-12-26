import { DatePipe } from '@angular/common';
import { Component, computed, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { AuthService } from '../../core/auth/auth.service';
import { TndPipe } from '../../shared/pipes/tnd.pipe';
import { UserNamePipe } from '../../shared/pipes/user-name.pipe';
import { Badge } from '../../shared/ui/badge';
import { LiveScene } from '../../shared/ui/live-scene';
import { STOPS, stopAt, tunisHour } from '../../shared/ui/places';
import { SeatsLeft } from '../cataloge/components/seats-left';
import { OfferService } from '../cataloge/offer.service';
import { TransportationService } from '../cataloge/transportation.service';
import { PaymentService } from '../payment/payment.service';
import { TicketService } from '../reclamation/ticket.service';

/** What needs attention today. It only reads the services of the modules. */
@Component({
  selector: 'app-dashboard',
  imports: [RouterLink, DatePipe, Badge, LiveScene, SeatsLeft, TndPipe, UserNamePipe],
  templateUrl: './dashboard.html',
  styleUrl: './dashboard.scss',
})
export class Dashboard {
  protected readonly auth = inject(AuthService);
  private readonly hour = tunisHour();
  protected readonly view = STOPS[stopAt(this.hour)].city;
  protected readonly greeting =
    this.hour < 5 || this.hour >= 18
      ? 'Good evening'
      : this.hour < 12
        ? 'Good morning'
        : 'Good afternoon';

  private readonly data = toSignal(
    forkJoin({
      offers: inject(OfferService).search(),
      trips: inject(TransportationService).search({ departureAfter: new Date().toISOString() }),
      payments: inject(PaymentService).list(),
      tickets: inject(TicketService).list(),
    }),
  );

  protected readonly openTickets = computed(() =>
    (this.data()?.tickets ?? []).filter((t) => t.status !== 'CLOSED'),
  );
  protected readonly lowSeats = computed(() =>
    (this.data()?.offers ?? [])
      .filter((o) => o.availableSeats <= 5)
      .sort((a, b) => a.availableSeats - b.availableSeats),
  );
  protected readonly nextTrips = computed(() => (this.data()?.trips ?? []).slice(0, 5));

  protected readonly received = computed(() =>
    (this.data()?.payments ?? [])
      .filter((p) => p.status === 'PAID')
      .reduce((sum, p) => sum + p.amount, 0),
  );
  /** Free seats by destination, for the bar chart. */
  protected readonly seats = computed(() => {
    const byCity = new Map<string, number>();
    for (const o of this.data()?.offers ?? []) {
      byCity.set(o.destination.city, (byCity.get(o.destination.city) ?? 0) + o.availableSeats);
    }
    const max = Math.max(1, ...byCity.values());
    return [...byCity]
      .map(([city, seats]) => ({ city, seats, width: (seats / max) * 100 }))
      .sort((a, b) => b.seats - a.seats);
  });
  protected readonly summary = computed(() => {
    const d = this.data();
    return d
      ? `${d.offers.length} offers on the site, ${this.openTickets().length} claims to answer.`
      : 'Loading…';
  });
}
