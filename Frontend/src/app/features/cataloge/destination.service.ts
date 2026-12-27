import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { DemoDb } from '../../core/demo/demo-db';
import { respond } from '../../core/demo/demo-response';
import { CatalogeApi } from './cataloge-api';
import { Destination, DestinationRequest } from './cataloge.models';

/** Microservice Cataloge. Gateway path: /cataloge/destinations. */
@Injectable({ providedIn: 'root' })
export class DestinationService {
  private readonly api = inject(CatalogeApi);
  private readonly db = inject(DemoDb);

  /** GET /cataloge/destinations */
  list(): Observable<Destination[]> {
    return this.api.list<Destination>('destinations', {}, () => respond(this.db.destinations));
  }

  /** POST /cataloge/destinations (AGENT, ADMIN). 409 if the destination already exists. */
  create(request: DestinationRequest): Observable<Destination> {
    return this.api.save<Destination>('POST', 'destinations', request);
  }

  /** PUT /cataloge/destinations/{id} (the agent who created it, ADMIN) */
  update(id: number, request: DestinationRequest): Observable<Destination> {
    return this.api.save<Destination>('PUT', `destinations/${id}`, request);
  }

  /** DELETE /cataloge/destinations/{id} (the agent who created it, ADMIN). 409 if it is still used. */
  delete(id: number): Observable<void> {
    return this.api.save<void>('DELETE', `destinations/${id}`);
  }
}
