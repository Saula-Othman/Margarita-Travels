import { Component, computed, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { OFFER_TYPES, OfferType } from '../cataloge/cataloge.models';
import { OfferCard } from '../cataloge/components/offer-card';
import { Poster } from '../cataloge/components/poster';
import { DestinationService } from '../cataloge/destination.service';
import { OfferService } from '../cataloge/offer.service';
import { Citrus } from '../../shared/ui/citrus';
import { Icon } from '../../shared/ui/icon';
import { STOPS } from '../../shared/ui/places';
import { DeparturesBoard } from './departures-board';
import { Deal, SkyHero } from './sky-hero';

/** Order of the posters on the home page: from sunrise to night. */
const HOURS = STOPS.map((s) => s.city);

@Component({
  selector: 'app-home',
  imports: [
    ReactiveFormsModule,
    RouterLink,
    Citrus,
    DeparturesBoard,
    Icon,
    OfferCard,
    Poster,
    SkyHero,
  ],
  templateUrl: './home.html',
  styleUrl: './home.scss',
})
export class Home {
  private readonly router = inject(Router);
  protected readonly types = OFFER_TYPES;

  protected readonly destinations = toSignal(inject(DestinationService).list(), {
    initialValue: [],
  });
  private readonly offers = toSignal(inject(OfferService).search({ available: true }), {
    initialValue: [],
  });

  protected readonly posters = computed(() =>
    this.destinations()
      .map((destination) => {
        const offers = this.offers().filter((o) => o.destination.id === destination.id);
        return { destination, count: offers.length, from: Math.min(...offers.map((o) => o.price)) };
      })
      .filter((p) => p.count > 0 && HOURS.includes(p.destination.city))
      .sort((a, b) => HOURS.indexOf(a.destination.city) - HOURS.indexOf(b.destination.city)),
  );

  /** Number of offers and first price of each city, for the sticker on the sky. */
  protected readonly deals = computed<Record<string, Deal>>(() =>
    Object.fromEntries(
      this.posters().map((p) => [
        p.destination.city,
        { destinationId: p.destination.id, count: p.count, from: p.from },
      ]),
    ),
  );

  /** Empty until a first trip is finished: the section is then hidden. */
  protected readonly mostBooked = computed(() =>
    this.offers()
      .filter((o) => o.bookingCount > 0)
      .sort((a, b) => b.bookingCount - a.bookingCount)
      .slice(0, 4),
  );

  protected readonly almostFull = computed(() =>
    [...this.offers()].sort((a, b) => a.availableSeats - b.availableSeats).slice(0, 4),
  );

  protected readonly type = signal<OfferType | ''>('');
  protected readonly form = inject(FormBuilder).nonNullable.group({
    destinationId: '',
    maxPrice: '',
  });

  protected chosenCity(): string {
    const id = Number(this.form.controls.destinationId.value);
    return this.destinations().find((d) => d.id === id)?.city ?? '';
  }

  protected slide(strip: HTMLElement, direction: 1 | -1): void {
    const calm = matchMedia('(prefers-reduced-motion: reduce)').matches;
    strip.scrollBy({
      left: direction * strip.clientWidth * 0.7,
      behavior: calm ? 'instant' : 'smooth',
    });
  }

  protected search(): void {
    const { destinationId, maxPrice } = this.form.getRawValue();
    this.router.navigate(['/offers'], {
      queryParams: {
        type: this.type() || null,
        destinationId: destinationId || null,
        maxPrice: maxPrice || null,
      },
    });
  }
}
