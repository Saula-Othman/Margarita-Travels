import { Component, effect, inject, input, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../../core/auth/auth.service';
import { UserNamePipe } from '../../../shared/pipes/user-name.pipe';
import { Badge } from '../../../shared/ui/badge';
import { Empty } from '../../../shared/ui/empty';
import { Icon } from '../../../shared/ui/icon';
import { Modal } from '../../../shared/ui/modal';
import { ToastService } from '../../../shared/ui/toast';
import { Booking } from '../../booking/booking.models';
import { BookingService } from '../../booking/booking.service';
import { Ticket } from '../ticket.models';
import { TicketService } from '../ticket.service';

@Component({
  selector: 'app-ticket-list',
  imports: [ReactiveFormsModule, RouterLink, Badge, Empty, Icon, Modal, UserNamePipe],
  templateUrl: './ticket-list.html',
  styleUrl: './ticket-list.scss',
})
export class TicketList {
  private readonly service = inject(TicketService);
  private readonly router = inject(Router);
  private readonly toast = inject(ToastService);
  protected readonly auth = inject(AuthService);

  /** /claims?bookingId=102 opens the form for that booking */
  readonly bookingId = input<string>();

  protected readonly tickets = signal<Ticket[] | undefined>(undefined);
  protected readonly bookings = signal<Booking[]>([]);
  protected readonly formOpen = signal(false);

  protected readonly form = inject(NonNullableFormBuilder).group({
    bookingId: ['', Validators.required],
    subject: ['', Validators.required],
    content: ['', Validators.required],
  });

  constructor() {
    this.service.list().subscribe((tickets) => this.tickets.set(tickets));
    if (!this.auth.isStaff()) {
      inject(BookingService)
        .mine()
        .subscribe((bookings) => this.bookings.set(bookings));
    }
    effect(() => {
      if (this.bookingId()) {
        this.openForm(this.bookingId());
      }
    });
  }

  protected openForm(bookingId = ''): void {
    this.form.reset({ bookingId });
    this.formOpen.set(true);
  }

  protected send(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const value = this.form.getRawValue();
    this.service.create({ ...value, bookingId: Number(value.bookingId) }).subscribe({
      next: (ticket) => {
        this.toast.success('Claim sent. The agency will answer here.');
        this.router.navigate(['/claims', ticket.id]);
      },
      error: (e) => this.toast.error(e),
    });
  }
}
