import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { AuthService } from '../../core/auth/auth.service';
import { DemoDb } from '../../core/demo/demo-db';
import { fail, respond } from '../../core/demo/demo-response';
import { Transportation, TransportationFilters, TransportationRequest } from './cataloge.models';

/** Microservice Cataloge. Gateway path: /cataloge/transportations. */
@Injectable({ providedIn: 'root' })
export class TransportationService {
  private readonly db = inject(DemoDb);
  private readonly auth = inject(AuthService);

  /** GET /cataloge/transportations?mode=&departureId=&arrivalId=&departureAfter=&maxPrice=&available= */
  search(filters: TransportationFilters = {}): Observable<Transportation[]> {
    return respond(
      this.db.transportations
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
        .sort((a, b) => a.departureTime.localeCompare(b.departureTime)),
    );
  }

  /** POST /cataloge/transportations (AGENT, ADMIN) */
  create(request: TransportationRequest): Observable<Transportation> {
    const transportation: Transportation = {
      id: this.db.nextId(this.db.transportations),
      userId: this.auth.userId(),
      createdAt: new Date().toISOString(),
      ...this.toTransportation(request),
    };
    this.db.transportations.push(transportation);
    return respond(transportation);
  }

  /** PUT /cataloge/transportations/{id} (AGENT, ADMIN) */
  update(id: number, request: TransportationRequest): Observable<Transportation> {
    const transportation = this.db.transportations.find((t) => t.id === id);
    if (!transportation) {
      return fail(404, `Transportation ${id} not found`);
    }
    return respond(Object.assign(transportation, this.toTransportation(request)));
  }

  /** DELETE /cataloge/transportations/{id} (AGENT, ADMIN) */
  delete(id: number): Observable<void> {
    this.db.transportations.splice(
      this.db.transportations.findIndex((t) => t.id === id),
      1,
    );
    return respond(undefined);
  }

  private toTransportation({
    departureDestinationId,
    arrivalDestinationId,
    ...rest
  }: TransportationRequest) {
    const find = (id: number) => this.db.destinations.find((d) => d.id === id)!;
    return {
      ...rest,
      departureDestination: find(departureDestinationId),
      arrivalDestination: find(arrivalDestinationId),
    };
  }
}
