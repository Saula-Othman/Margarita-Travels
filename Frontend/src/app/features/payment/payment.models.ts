export type PaymentStatus = 'PAID' | 'FAILED' | 'REFUNDED';
export type PaymentMethod = 'CARD' | 'TRANSFER' | 'AGENCY';

export interface Payment {
  id: number;
  bookingId: number;
  userId: string;
  amount: number;
  method: PaymentMethod;
  status: PaymentStatus;
  invoiceId: number;
}

export interface Invoice {
  id: number;
  issuedAt: string;
  payment: Payment;
}

export interface PaymentRequest {
  bookingId: number;
  method: PaymentMethod;
  promoCode?: string;
}

export const PAYMENT_METHODS: { value: PaymentMethod; label: string; help: string }[] = [
  { value: 'CARD', label: 'Bank card', help: 'Confirmed right away' },
  { value: 'TRANSFER', label: 'Bank transfer', help: 'Send the money within 48 hours' },
  { value: 'AGENCY', label: 'At the agency', help: 'Pay in cash or by card at the desk' },
];
