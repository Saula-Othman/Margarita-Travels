export type BookingStatus = 'PENDING' | 'CONFIRMED' | 'CANCELLED' | 'COMPLETED';

export interface Traveler {
  id: number;
  fullName: string;
  age: number;
}

/** Part of the price given back when the client cancels early enough. */
export interface CancellationPolicy {
  id: number;
  /** Hours before the start of the trip. After that, nothing is refunded. */
  deadlineHours: number;
  refundPercent: number;
}

export type PolicyRequest = Omit<CancellationPolicy, 'id'>;

export interface Booking {
  id: number;
  userId: string;
  offerId: number;
  status: BookingStatus;
  totalPrice: number;
  travelers: Traveler[];
  /** "2027-01-15" */
  startDate: string;
  cancellationPolicyId: number;
  /** Only on a cancelled booking. */
  refundAmount?: number;
}

export interface BookingRequest {
  offerId: number;
  travelers: Omit<Traveler, 'id'>[];
  startDate: string;
  cancellationPolicyId: number;
}

export const BOOKING_STATUSES: { value: BookingStatus; label: string }[] = [
  { value: 'PENDING', label: 'Waiting for payment' },
  { value: 'CONFIRMED', label: 'Confirmed' },
  { value: 'COMPLETED', label: 'Trip done' },
  { value: 'CANCELLED', label: 'Cancelled' },
];
