import { Booking, CancellationPolicy } from './booking.models';

/** Today as "2027-01-15", the format of <input type="date">. */
export function today(): string {
  const now = new Date();
  const two = (n: number) => String(n).padStart(2, '0');
  return `${now.getFullYear()}-${two(now.getMonth() + 1)}-${two(now.getDate())}`;
}

/** Last moment to cancel and still get money back. */
export function refundDeadline(startDate: string, policy: CancellationPolicy): Date {
  const deadline = new Date(`${startDate}T00:00:00`);
  deadline.setHours(deadline.getHours() - policy.deadlineHours);
  return deadline;
}

export function isRefundable(startDate: string, policy: CancellationPolicy): boolean {
  return new Date() <= refundDeadline(startDate, policy);
}

/** Same rule as the Booking service: only a paid booking, cancelled before the deadline. */
export function refundAmount(booking: Booking, policy: CancellationPolicy, paid: number): number {
  if (booking.status !== 'CONFIRMED' || !isRefundable(booking.startDate, policy)) {
    return 0;
  }
  return Math.round(paid * policy.refundPercent) / 100;
}

/** "50% back until 3 days before" */
export function policyLabel({ deadlineHours, refundPercent }: CancellationPolicy): string {
  if (refundPercent === 0) {
    return 'No refund';
  }
  if (deadlineHours === 0) {
    return `${refundPercent}% back until the start date`;
  }
  const days = deadlineHours / 24;
  const delay =
    Number.isInteger(days) && days > 1
      ? `${days} days`
      : `${deadlineHours} ${deadlineHours === 1 ? 'hour' : 'hours'}`;
  return `${refundPercent}% back until ${delay} before`;
}

export function canCancel(booking: Booking): boolean {
  return booking.status === 'PENDING' || booking.status === 'CONFIRMED';
}

/** The trip is paid and has started. */
export function canComplete(booking: Booking): boolean {
  return booking.status === 'CONFIRMED' && booking.startDate <= today();
}
