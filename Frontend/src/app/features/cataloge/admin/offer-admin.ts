import { Component, computed, inject, linkedSignal, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { TndPipe } from '../../../shared/pipes/tnd.pipe';
import { Confirm } from '../../../shared/ui/confirm';
import { Icon } from '../../../shared/ui/icon';
import { Modal } from '../../../shared/ui/modal';
import { Pagination } from '../../../shared/ui/pagination';
import { ToastService } from '../../../shared/ui/toast';
import { OFFER_TYPES, Offer, OfferType } from '../cataloge.models';
import { SeatsLeft } from '../components/seats-left';
import { DestinationService } from '../destination.service';
import { OfferService } from '../offer.service';

/** Model for every back office page: table, search, form in a popup, confirmation before deleting. */
@Component({
  selector: 'app-offer-admin',
  imports: [ReactiveFormsModule, Icon, Modal, Confirm, Pagination, SeatsLeft, TndPipe],
  templateUrl: './offer-admin.html',
})
export class OfferAdmin {
  private readonly service = inject(OfferService);
  private readonly toast = inject(ToastService);

  protected readonly types = OFFER_TYPES;
  protected readonly pageSize = 10;
  protected readonly destinations = toSignal(inject(DestinationService).list(), {
    initialValue: [],
  });

  private readonly offers = signal<Offer[]>([]);
  protected readonly query = signal('');
  protected readonly found = computed(() => {
    const q = this.query().trim().toLowerCase();
    return this.offers().filter((o) =>
      `${o.title} ${o.destination.city}`.toLowerCase().includes(q),
    );
  });
  protected readonly page = linkedSignal({ source: this.query, computation: () => 1 });
  protected readonly visible = computed(() =>
    this.found().slice((this.page() - 1) * this.pageSize, this.page() * this.pageSize),
  );

  protected readonly formOpen = signal(false);
  /** The offer being edited, or null for a new one. */
  protected readonly editing = signal<Offer | null>(null);
  protected readonly toDelete = signal<Offer | null>(null);

  protected readonly form = inject(NonNullableFormBuilder).group({
    title: ['', Validators.required],
    type: ['FLIGHT' as OfferType, Validators.required],
    destinationId: [0, Validators.min(1)],
    price: [0, [Validators.required, Validators.min(1)]],
    availableSeats: [0, [Validators.required, Validators.min(0)]],
  });

  constructor() {
    this.load();
  }

  private load(): void {
    this.service.search().subscribe((offers) => this.offers.set(offers.reverse()));
  }

  protected labelOf(type: OfferType): string {
    return this.types.find((t) => t.value === type)!.label;
  }

  protected add(): void {
    this.editing.set(null);
    this.form.reset();
    this.formOpen.set(true);
  }

  protected edit(offer: Offer): void {
    this.editing.set(offer);
    this.form.reset({ ...offer, destinationId: offer.destination.id });
    this.formOpen.set(true);
  }

  protected save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const value = this.form.getRawValue();
    const request = { ...value, destinationId: Number(value.destinationId) };
    const offer = this.editing();
    (offer ? this.service.update(offer.id, request) : this.service.create(request)).subscribe({
      next: () => {
        this.toast.success(offer ? 'Offer saved' : 'Offer added');
        this.formOpen.set(false);
        this.load();
      },
      error: (e) => this.toast.error(e),
    });
  }

  protected remove(): void {
    this.service.delete(this.toDelete()!.id).subscribe({
      next: () => {
        this.toast.success('Offer deleted');
        this.load();
      },
      error: (e) => this.toast.error(e),
    });
    this.toDelete.set(null);
  }
}
