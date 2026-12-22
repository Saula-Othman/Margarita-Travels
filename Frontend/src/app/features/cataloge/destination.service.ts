import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { AuthService } from '../../core/auth/auth.service';
import { DemoDb } from '../../core/demo/demo-db';
import { fail, respond } from '../../core/demo/demo-response';
import { Destination, DestinationRequest } from './cataloge.models';

/** Microservice Cataloge. Gateway path: /cataloge/destinations. */
@Injectable({ providedIn: 'root' })
export class DestinationService {
  private readonly db = inject(DemoDb);
  private readonly auth = inject(AuthService);

  /** GET /cataloge/destinations */
  list(): Observable<Destination[]> {
    return respond(this.db.destinations);
  }

  /** POST /cataloge/destinations (AGENT, ADMIN). 409 if the destination already exists. */
  create(request: DestinationRequest): Observable<Destination> {
    if (this.exists(request)) {
      return fail(409, `${request.city}, ${request.country} already exists`);
    }
    const destination = {
      id: this.db.nextId(this.db.destinations),
      userId: this.auth.userId(),
      ...request,
    };
    this.db.destinations.push(destination);
    return respond(destination);
  }

  /** PUT /cataloge/destinations/{id} (AGENT, ADMIN) */
  update(id: number, request: DestinationRequest): Observable<Destination> {
    if (this.exists(request, id)) {
      return fail(409, `${request.city}, ${request.country} already exists`);
    }
    return respond(
      Object.assign(
        this.db.destinations.find((d) => d.id === id)!,
        request,
      ),
    );
  }

  /** DELETE /cataloge/destinations/{id} (AGENT, ADMIN). 409 if it is still used. */
  delete(id: number): Observable<void> {
    const used =
      this.db.offers.some((o) => o.destination.id === id) ||
      this.db.transportations.some(
        (t) => t.departureDestination.id === id || t.arrivalDestination.id === id,
      );
    if (used) {
      return fail(
        409,
        'This destination is still used by offers or transport. Delete those first.',
      );
    }
    this.db.destinations.splice(
      this.db.destinations.findIndex((d) => d.id === id),
      1,
    );
    return respond(undefined);
  }

  private exists(request: DestinationRequest, exceptId?: number): boolean {
    const key = (d: DestinationRequest) => `${d.country}|${d.city}`.toLowerCase();
    return this.db.destinations.some((d) => d.id !== exceptId && key(d) === key(request));
  }
}
