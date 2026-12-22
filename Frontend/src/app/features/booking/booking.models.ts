export type BookingStatus = 'PENDING' | 'CONFIRMED' | 'CANCELLED' | 'COMPLETED';

export interface Traveler {
  id: number;
  fullName: string;
  age: number;
}

export interface Booking {
  id: number;
  userId: string;
  offerId: number;
  status: BookingStatus;
  totalPrice: number;
  travelers: Traveler[];
}

export interface BookingRequest {
  offerId: number;
  travelers: Omit<Traveler, 'id'>[];
}
