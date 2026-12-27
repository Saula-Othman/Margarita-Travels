import { Component, computed, inject, input, numberAttribute, signal } from '@angular/core';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { Router } from '@angular/router';
import { switchMap } from 'rxjs';
import { Empty } from '../../../shared/ui/empty';
import { Flaps } from '../../../shared/ui/flaps';
import { Icon } from '../../../shared/ui/icon';
import { TRANSPORT_MODES, TransportMode, TransportationFilters } from '../cataloge.models';
import { TransportationRow } from '../components/transportation-row';
import { DestinationService } from '../destination.service';
import { TransportationService } from '../transportation.service';

@Component({
  selector: 'app-transportation-search',
  imports: [TransportationRow, Empty, Flaps, Icon],
  templateUrl: './transportation-search.html',
  styleUrl: './transportation-search.scss',
})
export class TransportationSearch {
  private readonly router = inject(Router);
  private readonly service = inject(TransportationService);

  readonly mode = input<TransportMode>();
  readonly departureId = input<string>();
  readonly arrivalId = input<string>();
  readonly date = input<string>();

  protected readonly modes = TRANSPORT_MODES;
  protected readonly today = new Date().toISOString().slice(0, 10);
  protected readonly destinations = toSignal(inject(DestinationService).list(), {
    initialValue: [],
  });
  protected readonly onlyAvailable = signal(false);

  /** The two cities on the board at the top. */
  protected readonly fromCity = computed(() => this.cityOf(this.departureId()) ?? 'Anywhere');
  protected readonly toCity = computed(() => this.cityOf(this.arrivalId()) ?? 'Anywhere');

  private readonly filters = computed<TransportationFilters>(() => ({
    mode: this.mode(),
    departureId: this.departureId() ? numberAttribute(this.departureId()) : undefined,
    arrivalId: this.arrivalId() ? numberAttribute(this.arrivalId()) : undefined,
    // never a trip that has already left
    departureAfter: (this.date() ? new Date(`${this.date()}T00:00`) : new Date()).toISOString(),
    available: this.onlyAvailable(),
  }));
  protected readonly trips = toSignal(
    toObservable(this.filters).pipe(switchMap((f) => this.service.search(f))),
  );

  private cityOf(id: string | undefined): string | undefined {
    return this.destinations().find((d) => `${d.id}` === id)?.city;
  }

  protected set(name: 'mode' | 'departureId' | 'arrivalId' | 'date', value: string): void {
    this.router.navigate([], {
      queryParams: { [name]: value || null },
      queryParamsHandling: 'merge',
      replaceUrl: true,
    });
  }

  protected valueOf(event: Event): string {
    return (event.target as HTMLInputElement | HTMLSelectElement).value;
  }

  protected swap(): void {
    this.router.navigate([], {
      queryParams: { departureId: this.arrivalId() ?? null, arrivalId: this.departureId() ?? null },
      queryParamsHandling: 'merge',
      replaceUrl: true,
    });
  }

  protected clear(): void {
    this.onlyAvailable.set(false);
    this.router.navigate(['/transport']);
  }
}
