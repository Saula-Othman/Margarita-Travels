import { Injectable, inject } from '@angular/core';
import { Observable, tap } from 'rxjs';
import { DemoDb } from '../../core/demo/demo-db';
import { fail, respond } from '../../core/demo/demo-response';
import { CatalogeApi } from './cataloge-api';
import { Offer, OfferFilters, OfferRequest } from './cataloge.models';

/** Microservice Cataloge. Gateway path: /cataloge/offers. */
@Injectable({ providedIn: 'root' })
export class OfferService {
  private readonly api = inject(CatalogeApi);
  private readonly db = inject(DemoDb);

  /** GET /cataloge/offers?q=&type=&destinationId=&minPrice=&maxPrice=&available= */
  search(filters: OfferFilters = {}): Observable<Offer[]> {
    return this.api
      .list<Offer>('offers', filters, () => respond(this.sample(filters)))
      .pipe(tap((offers) => offers.forEach((offer) => this.share(offer))));
  }

  /** GET /cataloge/offers/{id} */
  get(id: number): Observable<Offer> {
    return this.api
      .get<Offer>(`offers/${id}`, () => {
        const offer = this.db.offers.find((o) => o.id === id);
        return offer ? respond(offer) : fail(404, `Offer ${id} not found`);
      })
      .pipe(tap((offer) => this.share(offer)));
  }

  /** POST /cataloge/offers (AGENT, ADMIN) */
  create(request: OfferRequest): Observable<Offer> {
    return this.api.save<Offer>('POST', 'offers', request);
  }

  /** PUT /cataloge/offers/{id} (the agent who created it, ADMIN) */
  update(id: number, request: OfferRequest): Observable<Offer> {
    return this.api.save<Offer>('PUT', `offers/${id}`, request);
  }

  /** DELETE /cataloge/offers/{id} (the agent who created it, ADMIN) */
  delete(id: number): Observable<void> {
    return this.api.save<void>('DELETE', `offers/${id}`);
  }

  /**
   * The pages of Booking still use the sample data, and they need the real offers there.
   * Delete this method when BookingService calls its microservice.
   */
  private share(offer: Offer): void {
    const known = this.db.offers.find((o) => o.id === offer.id);
    if (known) {
      Object.assign(known, offer);
    } else {
      this.db.offers.push(structuredClone(offer));
    }
  }

  private sample(filters: OfferFilters): Offer[] {
    const q = filters.q?.trim().toLowerCase();
    return this.db.offers.filter(
      (o) =>
        (!q || o.title.toLowerCase().includes(q)) &&
        (!filters.type || o.type === filters.type) &&
        (!filters.destinationId || o.destination.id === filters.destinationId) &&
        (filters.minPrice == null || o.price >= filters.minPrice) &&
        (filters.maxPrice == null || o.price <= filters.maxPrice) &&
        (!filters.available || o.availableSeats > 0),
    );
  }
}
