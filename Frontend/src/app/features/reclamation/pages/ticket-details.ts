import { Component, computed, effect, inject, input, numberAttribute, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../../core/auth/auth.service';
import { UserNamePipe } from '../../../shared/pipes/user-name.pipe';
import { Badge } from '../../../shared/ui/badge';
import { Empty } from '../../../shared/ui/empty';
import { Icon } from '../../../shared/ui/icon';
import { ToastService } from '../../../shared/ui/toast';
import { Ticket, TicketStatus } from '../ticket.models';
import { TicketService } from '../ticket.service';

@Component({
  selector: 'app-ticket-details',
  imports: [RouterLink, Badge, Empty, Icon, UserNamePipe],
  templateUrl: './ticket-details.html',
  styleUrl: './ticket-details.scss',
})
export class TicketDetails {
  private readonly service = inject(TicketService);
  private readonly toast = inject(ToastService);
  protected readonly auth = inject(AuthService);

  readonly id = input.required({ transform: numberAttribute });
  /** undefined while loading, null when it does not exist */
  protected readonly ticket = signal<Ticket | null | undefined>(undefined);
  protected readonly back = computed(() => (this.auth.isStaff() ? '/admin/claims' : '/claims'));
  protected readonly me = computed(() => (this.auth.isStaff() ? 'AGENCY' : 'CLIENT'));

  constructor() {
    effect(() => {
      this.service.get(this.id()).subscribe({
        next: (ticket) => this.ticket.set(ticket),
        error: () => this.ticket.set(null),
      });
    });
  }

  protected reply(event: Event, box: HTMLTextAreaElement): void {
    event.preventDefault();
    const content = box.value.trim();
    if (!content) {
      box.focus();
      return;
    }
    this.service.reply(this.id(), content).subscribe({
      next: (ticket) => {
        this.ticket.set(ticket);
        box.value = '';
      },
      error: (e) => this.toast.error(e),
    });
  }

  protected setStatus(status: TicketStatus): void {
    this.service.setStatus(this.id(), status).subscribe({
      next: (ticket) => {
        this.ticket.set(ticket);
        this.toast.success(status === 'CLOSED' ? 'Claim closed' : 'Claim open again');
      },
      error: (e) => this.toast.error(e),
    });
  }
}
