import { IconName } from '../../shared/ui/icons';

export type OfferType = 'FLIGHT' | 'HOTEL' | 'TOUR';
export type TransportMode = 'PLANE' | 'TRAIN' | 'BUS' | 'FERRY';

export interface Destination {
  id: number;
  country: string;
  city: string;
  userId: string;
}

export interface Offer {
  id: number;
  title: string;
  type: OfferType;
  /** Price for one traveler, in TND. */
  price: number;
  availableSeats: number;
  userId: string;
  createdAt: string;
  destination: Destination;
  /** From Reviews. null when nobody has reviewed the offer. */
  averageRating: number | null;
  reviewCount: number;
  /** Finished trips, from Booking. */
  bookingCount: number;
}

export interface Transportation {
  id: number;
  mode: TransportMode;
  company: string;
  departureDestination: Destination;
  arrivalDestination: Destination;
  departureTime: string;
  arrivalTime: string;
  price: number;
  availableSeats: number;
  userId: string;
  createdAt: string;
}

export interface OfferFilters {
  q?: string;
  type?: OfferType;
  destinationId?: number;
  minPrice?: number;
  maxPrice?: number;
  available?: boolean;
}

export interface TransportationFilters {
  mode?: TransportMode;
  departureId?: number;
  arrivalId?: number;
  departureAfter?: string;
  maxPrice?: number;
  available?: boolean;
}

export type DestinationRequest = Pick<Destination, 'country' | 'city'>;

export type OfferRequest = Pick<Offer, 'title' | 'type' | 'price' | 'availableSeats'> & {
  destinationId: number;
};

export type TransportationRequest = Pick<
  Transportation,
  'mode' | 'company' | 'departureTime' | 'arrivalTime' | 'price' | 'availableSeats'
> & { departureDestinationId: number; arrivalDestinationId: number };

export const OFFER_TYPES: { value: OfferType; label: string; icon: IconName }[] = [
  { value: 'FLIGHT', label: 'Flight', icon: 'plane' },
  { value: 'HOTEL', label: 'Hotel', icon: 'hotel' },
  { value: 'TOUR', label: 'Tour', icon: 'map' },
];

/** "Flight to Paris", but "Hotel in Paris". */
export function placeOf(type: OfferType | undefined, city: string): string {
  return `${type === 'FLIGHT' ? 'to' : 'in'} ${city}`;
}

export const TRANSPORT_MODES: { value: TransportMode; label: string; icon: IconName }[] = [
  { value: 'PLANE', label: 'Plane', icon: 'plane' },
  { value: 'TRAIN', label: 'Train', icon: 'train-front' },
  { value: 'BUS', label: 'Bus', icon: 'bus' },
  { value: 'FERRY', label: 'Ferry', icon: 'ship' },
];
