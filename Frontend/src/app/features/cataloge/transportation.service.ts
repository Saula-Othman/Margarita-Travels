import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { DemoDb } from '../../core/demo/demo-db';
import { respond } from '../../core/demo/demo-response';
import { CatalogeApi } from './cataloge-api';
import { Transportation, TransportationFilters, TransportationRequest } from './cataloge.models';

/** Microservice Cataloge. Gateway path: /cataloge/transportations. */
@Injectable({ providedIn: 'root' })
export class TransportationService {
  private readonly api = inject(CatalogeApi);
  private readonly db = inject(DemoDb);

  /** GET /cataloge/transportations?mode=&departureId=&arrivalId=&departureAfter=&maxPrice=&available= */
  search(filters: TransportationFilters = {}): Observable<Transportation[]> {
    return this.api.list<Transportation>('transportations', filters, () =>
      respond(this.sample(filters)),
    );
  }

  /** POST /cataloge/transportations (AGENT, ADMIN) */
  create(request: TransportationRequest): Observable<Transportation> {
    return this.api.save<Transportation>('POST', 'transportations', request);
  }

  /** PUT /cataloge/transportations/{id} (the agent who created it, ADMIN) */
  update(id: number, request: TransportationRequest): Observable<Transportation> {
    return this.api.save<Transportation>('PUT', `transportations/${id}`, request);
  }

  /** DELETE /cataloge/transportations/{id} (the agent who created it, ADMIN) */
  delete(id: number): Observable<void> {
    return this.api.save<void>('DELETE', `transportations/${id}`);
  }

  private sample(filters: TransportationFilters): Transportation[] {
    return this.db.transportations
      .filter(
        (t) =>
          (!filters.mode || t.mode === filters.mode) &&
          (!filters.departureId || t.departureDestination.id === filters.departureId) &&
          (!filters.arrivalId || t.arrivalDestination.id === filters.arrivalId) &&
          (!filters.departureAfter ||
            new Date(t.departureTime) >= new Date(filters.departureAfter)) &&
          (filters.maxPrice == null || t.price <= filters.maxPrice) &&
          (!filters.available || t.availableSeats > 0),
      )
      .sort((a, b) => a.departureTime.localeCompare(b.departureTime));
  }
}
