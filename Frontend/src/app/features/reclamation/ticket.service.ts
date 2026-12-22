import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { AuthService } from '../../core/auth/auth.service';
import { DemoDb } from '../../core/demo/demo-db';
import { fail, respond } from '../../core/demo/demo-response';
import { Ticket, TicketRequest, TicketStatus } from './ticket.models';

/** Microservice Reclamation. Gateway path: /reclamation/tickets. */
@Injectable({ providedIn: 'root' })
export class TicketService {
  private readonly db = inject(DemoDb);
  private readonly auth = inject(AuthService);

  /** GET /reclamation/tickets. NOT IN THE CONTRACT YET. A client gets their own tickets, staff get all. */
  list(): Observable<Ticket[]> {
    const all = this.auth.isStaff();
    return respond(this.db.tickets.filter((t) => all || t.userId === this.auth.userId()).reverse());
  }

  /** GET /reclamation/tickets/{id} */
  get(id: number): Observable<Ticket> {
    const ticket = this.db.tickets.find((t) => t.id === id);
    return ticket ? respond(ticket) : fail(404, `Claim ${id} not found`);
  }

  /** POST /reclamation/tickets */
  create(request: TicketRequest): Observable<Ticket> {
    const ticket: Ticket = {
      id: this.db.nextId(this.db.tickets),
      userId: this.auth.userId(),
      bookingId: request.bookingId,
      subject: request.subject,
      status: 'OPEN',
      messages: [{ id: Date.now(), sender: 'CLIENT', content: request.content }],
    };
    this.db.tickets.push(ticket);
    return respond(ticket);
  }

  /** POST /reclamation/tickets/{id}/messages */
  reply(id: number, content: string): Observable<Ticket> {
    const ticket = this.db.tickets.find((t) => t.id === id)!;
    const staff = this.auth.isStaff();
    ticket.messages.push({ id: Date.now(), sender: staff ? 'AGENCY' : 'CLIENT', content });
    if (staff && ticket.status === 'OPEN') {
      ticket.status = 'IN_PROGRESS';
    }
    return respond(ticket);
  }

  /** PATCH /reclamation/tickets/{id}/status */
  setStatus(id: number, status: TicketStatus): Observable<Ticket> {
    const ticket = this.db.tickets.find((t) => t.id === id)!;
    ticket.status = status;
    return respond(ticket);
  }
}
