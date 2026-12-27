import {
  ApplicationRef,
  Component,
  computed,
  effect,
  inject,
  input,
  linkedSignal,
  numberAttribute,
  signal,
  untracked,
} from '@angular/core';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { debounceTime, switchMap } from 'rxjs';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Empty } from '../../../shared/ui/empty';
import { Icon } from '../../../shared/ui/icon';
import { LiveScene } from '../../../shared/ui/live-scene';
import { morph } from '../../../shared/ui/morph';
import { Pagination } from '../../../shared/ui/pagination';
import { OFFER_TYPES, Offer, OfferFilters, OfferType, placeOf } from '../cataloge.models';
import { OfferCard } from '../components/offer-card';
import { DestinationService } from '../destination.service';
import { OfferService } from '../offer.service';

type Sort = 'recent' | 'rated' | 'popular' | 'cheap' | 'expensive';

const ORDER: Record<Sort, (a: Offer, b: Offer) => number> = {
  recent: (a, b) => b.createdAt.localeCompare(a.createdAt),
  rated: (a, b) => (b.averageRating ?? 0) - (a.averageRating ?? 0) || b.reviewCount - a.reviewCount,
  popular: (a, b) => b.bookingCount - a.bookingCount,
  cheap: (a, b) => a.price - b.price,
  expensive: (a, b) => b.price - a.price,
};

/** The filters live in the address bar, so a search can be shared or found again with the back button. */
@Component({
  selector: 'app-offer-list',
  imports: [ReactiveFormsModule, OfferCard, Pagination, Empty, Icon, LiveScene],
  templateUrl: './offer-list.html',
  styleUrl: './offer-list.scss',
})
export class OfferList {
  private readonly router = inject(Router);
  private readonly offerService = inject(OfferService);

  // query parameters, given by the router
  readonly q = input<string>();
  readonly type = input<OfferType>();
  readonly destinationId = input<string>();
  readonly maxPrice = input<string>();
  readonly available = input<string>();

  protected readonly types = OFFER_TYPES;
  protected readonly pageSize = 9;
  protected readonly filtersOpen = signal(false);
  protected readonly destinations = toSignal(inject(DestinationService).list(), {
    initialValue: [],
  });

  private readonly filters = computed<OfferFilters>(() => ({
    q: this.q(),
    type: this.type(),
    destinationId: this.destinationId() ? numberAttribute(this.destinationId()) : undefined,
    maxPrice: this.maxPrice() ? numberAttribute(this.maxPrice()) : undefined,
    available: this.available() === 'true',
  }));
  /** undefined while loading */
  private readonly results = toSignal(
    toObservable(this.filters).pipe(switchMap((filters) => this.offerService.search(filters))),
  );

  protected readonly sort = signal<Sort>('recent');
  protected readonly offers = computed(() => {
    const offers = this.results();
    return offers && [...offers].sort(ORDER[this.sort()]);
  });
  /** Goes back to page 1 when the results change. */
  protected readonly page = linkedSignal({ source: this.offers, computation: () => 1 });
  protected readonly visible = computed(() =>
    this.offers()?.slice((this.page() - 1) * this.pageSize, this.page() * this.pageSize),
  );

  /** What is on screen: the same cards, but they move to their new place when the filters change. */
  protected readonly shown = signal<Offer[] | undefined>(undefined);

  /** City of the filter: it changes the picture at the top of the page. */
  protected readonly city = computed(
    () => this.destinations().find((d) => d.id === this.filters().destinationId)?.city,
  );
  protected readonly heading = computed(() => {
    const city = this.city();
    const type = this.types.find((t) => t.value === this.type());
    const what = type ? `${type.label}s` : 'Offers';
    return city ? `${what} ${placeOf(this.type(), city)}` : what;
  });

  protected readonly form = inject(FormBuilder).nonNullable.group({
    q: '',
    type: '',
    destinationId: '',
    maxPrice: '',
    available: false,
  });

  constructor() {
    const app = inject(ApplicationRef);
    effect(() => {
      const next = this.visible();
      const first = untracked(this.shown) === undefined;
      if (first) this.shown.set(next);
      else morph(app, () => this.shown.set(next));
    });
    // address bar to form
    effect(() => {
      this.form.setValue(
        {
          q: this.q() ?? '',
          type: this.type() ?? '',
          destinationId: this.destinationId() ?? '',
          maxPrice: this.maxPrice() ?? '',
          available: this.available() === 'true',
        },
        { emitEvent: false },
      );
    });
    // form to address bar
    this.form.valueChanges.pipe(debounceTime(250), takeUntilDestroyed()).subscribe(() => {
      const { q, type, destinationId, maxPrice, available } = this.form.getRawValue();
      this.router.navigate([], {
        queryParams: {
          q: q || null,
          type: type || null,
          destinationId: destinationId || null,
          maxPrice: maxPrice || null,
          available: available || null,
        },
        replaceUrl: true,
      });
    });
  }

  protected clear(): void {
    this.router.navigate(['/offers']);
  }

  protected setSort(event: Event): void {
    this.sort.set((event.target as HTMLSelectElement).value as Sort);
  }
}
