import { Component, computed, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { OFFER_TYPES, OfferType } from '../cataloge/cataloge.models';
import { OfferCard } from '../cataloge/components/offer-card';
import { Poster } from '../cataloge/components/poster';
import { DestinationService } from '../cataloge/destination.service';
import { OfferService } from '../cataloge/offer.service';
import { HeroScene } from './hero-scene';
import { Icon } from '../../shared/ui/icon';

/** Order of the posters on the home page: from sunrise to night. */
const HOURS = ['Istanbul', 'Zermatt', 'Djerba', 'Rome', 'Tozeur', 'Santorini', 'Paris', 'Dubai'];

@Component({
  selector: 'app-home',
  imports: [ReactiveFormsModule, RouterLink, OfferCard, Poster, HeroScene, Icon],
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

  protected readonly almostFull = computed(() =>
    [...this.offers()].sort((a, b) => a.availableSeats - b.availableSeats).slice(0, 4),
  );

  protected readonly type = signal<OfferType | ''>('');
  protected readonly form = inject(FormBuilder).nonNullable.group({
    destinationId: '',
    maxPrice: '',
  });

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
