import { Component, computed, input } from '@angular/core';

type Tone = 'ok' | 'warn' | 'danger' | 'info' | 'neutral';

/** Every status of the project, with its text and color. Add new ones here. */
const STATUSES: Record<string, { label: string; tone: Tone }> = {
  PENDING: { label: 'Waiting for payment', tone: 'warn' },
  CONFIRMED: { label: 'Confirmed', tone: 'ok' },
  CANCELLED: { label: 'Cancelled', tone: 'danger' },
  COMPLETED: { label: 'Trip done', tone: 'neutral' },
  PAID: { label: 'Paid', tone: 'ok' },
  FAILED: { label: 'Failed', tone: 'danger' },
  REFUNDED: { label: 'Refunded', tone: 'neutral' },
  OPEN: { label: 'Open', tone: 'warn' },
  IN_PROGRESS: { label: 'In progress', tone: 'info' },
  CLOSED: { label: 'Closed', tone: 'neutral' },
  ACTIVE: { label: 'Active', tone: 'ok' },
  EXPIRED: { label: 'Expired', tone: 'neutral' },
};

/** <app-badge [status]="booking.status" /> */
@Component({
  selector: 'app-badge',
  template: `<span [class]="view().tone">{{ view().label }}</span>`,
  styles: `
    span {
      display: inline-block;
      padding: 0.1875rem 0.625rem;
      border-radius: 6px;
      font-size: var(--text-sm);
      font-weight: 600;
      white-space: nowrap;
    }
    .ok {
      background: var(--ok-pale);
      color: var(--ok);
    }
    .warn {
      background: var(--warn-pale);
      color: var(--warn);
    }
    .danger {
      background: var(--danger-pale);
      color: var(--danger);
    }
    .info {
      background: var(--sky-pale);
      color: var(--sea-dark);
    }
    .neutral {
      background: #e6edf1;
      color: var(--ink-soft);
    }
  `,
})
export class Badge {
  readonly status = input.required<string>();
  protected readonly view = computed(
    () => STATUSES[this.status()] ?? { label: this.status(), tone: 'neutral' as Tone },
  );
}
