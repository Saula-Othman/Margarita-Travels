import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, computed, inject, input, numberAttribute } from '@angular/core';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { catchError, map, of, switchMap } from 'rxjs';
import { TndPipe } from '../../../shared/pipes/tnd.pipe';
import { Citrus } from '../../../shared/ui/citrus';
import { Empty } from '../../../shared/ui/empty';
import { Icon } from '../../../shared/ui/icon';
import { LiveScene } from '../../../shared/ui/live-scene';
import { RouteLine } from '../../../shared/ui/route-line';
import { ReviewList } from '../../reviews/review-list';
import { OFFER_TYPES, TRANSPORT_MODES, placeOf } from '../cataloge.models';
import { OfferCard } from '../components/offer-card';
import { OfferRating } from '../components/offer-rating';
import { SeatsLeft } from '../components/seats-left';
import { OfferService } from '../offer.service';
import { TransportationService } from '../transportation.service';

@Component({
  selector: 'app-offer-details',
  imports: [
    RouterLink,
    DatePipe,
    DecimalPipe,
    TndPipe,
    Empty,
    Icon,
    Citrus,
    LiveScene,
    RouteLine,
    SeatsLeft,
    OfferCard,
    OfferRating,
    ReviewList,
  ],
  templateUrl: './offer-details.html',
  styleUrl: './offer-details.scss',
})
export class OfferDetails {
  private readonly offerService = inject(OfferService);
  private readonly transportationService = inject(TransportationService);

  readonly id = input.required({ transform: numberAttribute });

  /** undefined while loading, null when the offer does not exist */
  protected readonly offer = toSignal(
    toObservable(this.id).pipe(
      switchMap((id) => this.offerService.get(id).pipe(catchError(() => of(null)))),
    ),
  );
  protected readonly type = computed(() => OFFER_TYPES.find((t) => t.value === this.offer()?.type));

  protected readonly placeOf = placeOf;

  private readonly destinationId = computed(() => this.offer()?.destination.id);

  protected readonly transports = toSignal(
    toObservable(this.destinationId).pipe(
      switchMap((id) =>
        id
          ? this.transportationService.search({
              arrivalId: id,
              available: true,
              departureAfter: new Date().toISOString(),
            })
          : of([]),
      ),
      map((list) =>
        list
          .slice(0, 3)
          .map((t) => ({ ...t, icon: TRANSPORT_MODES.find((m) => m.value === t.mode)!.icon })),
      ),
    ),
    { initialValue: [] },
  );

  private readonly sameCity = toSignal(
    toObservable(this.destinationId).pipe(
      switchMap((id) => (id ? this.offerService.search({ destinationId: id }) : of([]))),
    ),
    { initialValue: [] },
  );
  protected readonly others = computed(() =>
    this.sameCity()
      .filter((o) => o.id !== this.id())
      .slice(0, 3),
  );
}
