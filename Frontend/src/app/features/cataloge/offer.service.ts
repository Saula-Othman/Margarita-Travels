import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { AuthService } from '../../core/auth/auth.service';
import { DemoDb } from '../../core/demo/demo-db';
import { fail, respond } from '../../core/demo/demo-response';
import { Offer, OfferFilters, OfferRequest } from './cataloge.models';

/** Microservice Cataloge. Gateway path: /cataloge/offers. */
@Injectable({ providedIn: 'root' })
export class OfferService {
  private readonly db = inject(DemoDb);
  private readonly auth = inject(AuthService);

  /** GET /cataloge/offers?q=&type=&destinationId=&minPrice=&maxPrice=&available= */
  search(filters: OfferFilters = {}): Observable<Offer[]> {
    const q = filters.q?.trim().toLowerCase();
    return respond(
      this.db.offers.filter(
        (o) =>
          (!q || o.title.toLowerCase().includes(q)) &&
          (!filters.type || o.type === filters.type) &&
          (!filters.destinationId || o.destination.id === filters.destinationId) &&
          (filters.minPrice == null || o.price >= filters.minPrice) &&
          (filters.maxPrice == null || o.price <= filters.maxPrice) &&
          (!filters.available || o.availableSeats > 0),
      ),
    );
  }

  /** GET /cataloge/offers/{id} */
  get(id: number): Observable<Offer> {
    const offer = this.db.offers.find((o) => o.id === id);
    return offer ? respond(offer) : fail(404, `Offer ${id} not found`);
  }

  /** POST /cataloge/offers (AGENT, ADMIN) */
  create(request: OfferRequest): Observable<Offer> {
    const offer: Offer = {
      id: this.db.nextId(this.db.offers),
      userId: this.auth.userId(),
      createdAt: new Date().toISOString(),
      ...this.toOffer(request),
    };
    this.db.offers.push(offer);
    return respond(offer);
  }

  /** PUT /cataloge/offers/{id} (AGENT, ADMIN) */
  update(id: number, request: OfferRequest): Observable<Offer> {
    const offer = this.db.offers.find((o) => o.id === id);
    if (!offer) {
      return fail(404, `Offer ${id} not found`);
    }
    return respond(Object.assign(offer, this.toOffer(request)));
  }

  /** DELETE /cataloge/offers/{id} (AGENT, ADMIN) */
  delete(id: number): Observable<void> {
    const index = this.db.offers.findIndex((o) => o.id === id);
    if (index < 0) {
      return fail(404, `Offer ${id} not found`);
    }
    this.db.offers.splice(index, 1);
    return respond(undefined);
  }

  private toOffer({ destinationId, ...rest }: OfferRequest) {
    return { ...rest, destination: this.db.destinations.find((d) => d.id === destinationId)! };
  }
}
