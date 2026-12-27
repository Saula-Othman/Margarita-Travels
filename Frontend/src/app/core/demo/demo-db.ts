import { Injectable } from '@angular/core';
import { Booking, CancellationPolicy } from '../../features/booking/booking.models';
import {
  Destination,
  Offer,
  OfferType,
  Transportation,
  TransportMode,
} from '../../features/cataloge/cataloge.models';
import { LoyaltyAccount, PromoCode } from '../../features/loyalty/loyalty.models';
import { Payment } from '../../features/payment/payment.models';
import { Review } from '../../features/reviews/review.models';
import { Ticket } from '../../features/reclamation/ticket.models';
import { UserProfile } from '../../features/user/user.models';

const CLIENT = '11111111-1111-4111-8111-111111111111';
const AGENT = '22222222-2222-4222-8222-222222222222';
const ADMIN = '33333333-3333-4333-8333-333333333333';
const LEILA = '44444444-4444-4444-8444-444444444444';
const KARIM = '55555555-5555-4555-8555-555555555555';

/** Dates move with today, so the demo never looks out of date. */
function inDays(days: number, hour = 9, minute = 0): string {
  const date = new Date();
  date.setDate(date.getDate() + days);
  date.setHours(hour, minute, 0, 0);
  return date.toISOString();
}

/**
 * DEMO data, kept in memory: a page refresh resets it. Every service reads from here until its
 * microservice is ready. When no service uses it any more, delete the folder core/demo.
 */
@Injectable({ providedIn: 'root' })
export class DemoDb {
  readonly destinations: Destination[] = [
    ['Tunisia', 'Tunis'],
    ['Türkiye', 'Istanbul'],
    ['Switzerland', 'Zermatt'],
    ['Tunisia', 'Djerba'],
    ['Italy', 'Rome'],
    ['Tunisia', 'Tozeur'],
    ['Greece', 'Santorini'],
    ['France', 'Paris'],
    ['United Arab Emirates', 'Dubai'],
  ].map(([country, city], i) => ({ id: i + 1, country, city, userId: AGENT }));

  readonly offers: Offer[] = (
    [
      ['Return flight from Tunis to Paris', 'FLIGHT', 690, 14, 'Paris'],
      ['4 nights near Montmartre', 'HOTEL', 1450, 6, 'Paris'],
      ['The Louvre and the Seine in one day', 'TOUR', 320, 3, 'Paris'],
      ['Return flight from Tunis to Istanbul', 'FLIGHT', 780, 22, 'Istanbul'],
      ['5 nights in Sultanahmet', 'HOTEL', 1290, 9, 'Istanbul'],
      ['Two days on the Bosphorus', 'TOUR', 410, 12, 'Istanbul'],
      ['Return flight from Tunis to Rome', 'FLIGHT', 540, 18, 'Rome'],
      ['3 nights in Trastevere', 'HOTEL', 980, 0, 'Rome'],
      ['Colosseum and Forum with a guide', 'TOUR', 260, 8, 'Rome'],
      ['7 nights by the beach', 'HOTEL', 890, 15, 'Djerba'],
      ['Kitesurf week on the lagoon', 'TOUR', 1150, 4, 'Djerba'],
      ['Two nights in the dunes', 'TOUR', 420, 10, 'Tozeur'],
      ['3 nights in an oasis guesthouse', 'HOTEL', 510, 7, 'Tozeur'],
      ['6 nights facing the caldera', 'HOTEL', 2350, 5, 'Santorini'],
      ['Ski week with lessons', 'TOUR', 3200, 2, 'Zermatt'],
      ['Return flight from Tunis to Dubai', 'FLIGHT', 1490, 30, 'Dubai'],
      ['Medina walk with a local cook', 'TOUR', 95, 12, 'Tunis'],
    ] as [string, OfferType, number, number, string][]
  ).map(([title, type, price, availableSeats, city], i) => ({
    id: i + 1,
    title,
    type,
    price,
    availableSeats,
    userId: AGENT,
    createdAt: inDays(-40 + i * 2),
    destination: this.city(city),
    averageRating: null,
    reviewCount: 0,
    bookingCount: 0,
  }));

  readonly transportations: Transportation[] = (
    [
      ['PLANE', 'Tunisair', 'Tunis', 'Paris', inDays(6, 8, 15), 150, 345, 21],
      ['PLANE', 'Nouvelair', 'Tunis', 'Istanbul', inDays(7, 13, 40), 165, 390, 34],
      ['PLANE', 'Tunisair', 'Tunis', 'Rome', inDays(9, 10, 5), 85, 270, 12],
      ['BUS', 'SNTRI', 'Tunis', 'Djerba', inDays(3, 21, 0), 510, 42, 26],
      ['BUS', 'SNTRI', 'Tunis', 'Tozeur', inDays(4, 7, 30), 420, 36, 4],
      ['PLANE', 'Tunisair Express', 'Tunis', 'Djerba', inDays(5, 17, 20), 60, 120, 0],
      ['TRAIN', 'Trenitalia', 'Rome', 'Paris', inDays(12, 6, 45), 660, 410, 17],
      ['FERRY', 'Blue Star Ferries', 'Istanbul', 'Santorini', inDays(14, 19, 0), 900, 330, 48],
      ['PLANE', 'Emirates', 'Tunis', 'Dubai', inDays(15, 15, 25), 340, 760, 40],
      ['PLANE', 'Tunisair', 'Paris', 'Tunis', inDays(11, 12, 10), 155, 350, 19],
    ] as [TransportMode, string, string, string, string, number, number, number][]
  ).map(([mode, company, from, to, departureTime, minutes, price, availableSeats], i) => ({
    id: i + 1,
    mode,
    company,
    departureDestination: this.city(from),
    arrivalDestination: this.city(to),
    departureTime,
    arrivalTime: new Date(new Date(departureTime).getTime() + minutes * 60_000).toISOString(),
    price,
    availableSeats,
    userId: AGENT,
    createdAt: inDays(-10),
  }));

  readonly cancellationPolicies: CancellationPolicy[] = [
    { id: 1, deadlineHours: 168, refundPercent: 100 },
    { id: 2, deadlineHours: 72, refundPercent: 50 },
    { id: 3, deadlineHours: 24, refundPercent: 25 },
  ];

  readonly bookings: Booking[] = [
    {
      id: 101,
      userId: CLIENT,
      offerId: 12,
      status: 'COMPLETED',
      totalPrice: 840,
      startDate: inDays(-35, 12).slice(0, 10),
      cancellationPolicyId: 1,
      travelers: [
        { id: 1, fullName: 'Sami Ben Ali', age: 31 },
        { id: 2, fullName: 'Nour Ben Ali', age: 29 },
      ],
    },
    {
      id: 102,
      userId: CLIENT,
      offerId: 5,
      status: 'CONFIRMED',
      totalPrice: 1290,
      startDate: inDays(21, 12).slice(0, 10),
      cancellationPolicyId: 1,
      travelers: [{ id: 3, fullName: 'Sami Ben Ali', age: 31 }],
    },
    {
      id: 103,
      userId: CLIENT,
      offerId: 9,
      status: 'PENDING',
      totalPrice: 520,
      startDate: inDays(30, 12).slice(0, 10),
      cancellationPolicyId: 2,
      travelers: [
        { id: 4, fullName: 'Sami Ben Ali', age: 31 },
        { id: 5, fullName: 'Nour Ben Ali', age: 29 },
      ],
    },
    {
      id: 104,
      userId: LEILA,
      offerId: 2,
      status: 'COMPLETED',
      totalPrice: 1450,
      startDate: inDays(-20, 12).slice(0, 10),
      cancellationPolicyId: 2,
      travelers: [{ id: 6, fullName: 'Leila Trabelsi', age: 42 }],
    },
    {
      id: 105,
      userId: KARIM,
      offerId: 14,
      status: 'CONFIRMED',
      totalPrice: 4700,
      startDate: inDays(2, 12).slice(0, 10),
      cancellationPolicyId: 2,
      travelers: [
        { id: 7, fullName: 'Karim Jaziri', age: 38 },
        { id: 8, fullName: 'Ines Jaziri', age: 36 },
      ],
    },
    {
      id: 106,
      userId: LEILA,
      offerId: 7,
      status: 'CONFIRMED',
      totalPrice: 540,
      startDate: inDays(-3, 12).slice(0, 10),
      cancellationPolicyId: 1,
      travelers: [{ id: 9, fullName: 'Leila Trabelsi', age: 42 }],
    },
  ];

  readonly payments: Payment[] = [
    {
      id: 201,
      bookingId: 101,
      userId: CLIENT,
      amount: 840,
      method: 'CARD',
      status: 'PAID',
      invoiceId: 301,
    },
    {
      id: 202,
      bookingId: 102,
      userId: CLIENT,
      amount: 1290,
      method: 'CARD',
      status: 'PAID',
      invoiceId: 302,
    },
    {
      id: 203,
      bookingId: 104,
      userId: LEILA,
      amount: 1450,
      method: 'TRANSFER',
      status: 'PAID',
      invoiceId: 303,
    },
    {
      id: 204,
      bookingId: 105,
      userId: KARIM,
      amount: 4700,
      method: 'AGENCY',
      status: 'PAID',
      invoiceId: 304,
    },
    {
      id: 205,
      bookingId: 106,
      userId: LEILA,
      amount: 540,
      method: 'CARD',
      status: 'PAID',
      invoiceId: 305,
    },
  ];
  readonly invoiceDates: Record<number, string> = {
    301: inDays(-38),
    302: inDays(-4),
    303: inDays(-25),
    304: inDays(-2),
    305: inDays(-12),
  };

  readonly reviews: Review[] = [
    {
      id: 1,
      userId: LEILA,
      offerId: 2,
      rating: 5,
      comment: 'Quiet street, five minutes from the metro.',
    },
    {
      id: 2,
      userId: KARIM,
      offerId: 2,
      rating: 4,
      comment: 'Good breakfast. The room was small for two.',
    },
    {
      id: 3,
      userId: LEILA,
      offerId: 12,
      rating: 5,
      comment: 'Dinner by the fire, then more stars than I could count.',
    },
    {
      id: 4,
      userId: KARIM,
      offerId: 5,
      rating: 4,
      comment: 'You can walk to everything. Ask for a room at the back.',
    },
    {
      id: 5,
      userId: LEILA,
      offerId: 9,
      rating: 3,
      comment: 'Great guide, but the group was too big.',
    },
  ];

  readonly tickets: Ticket[] = [
    {
      id: 1,
      userId: CLIENT,
      bookingId: 102,
      subject: 'Change of room',
      status: 'IN_PROGRESS',
      messages: [
        { id: 1, sender: 'CLIENT', content: 'Can we have a room on a higher floor, please?' },
        { id: 2, sender: 'AGENCY', content: 'We asked the hotel. They will answer tomorrow.' },
      ],
    },
    {
      id: 2,
      userId: KARIM,
      bookingId: 105,
      subject: 'Transfer from the port',
      status: 'OPEN',
      messages: [
        {
          id: 3,
          sender: 'CLIENT',
          content: 'Is the transfer from the port to the hotel included?',
        },
      ],
    },
    {
      id: 3,
      userId: CLIENT,
      bookingId: 101,
      subject: 'Forgotten jacket',
      status: 'CLOSED',
      messages: [
        { id: 4, sender: 'CLIENT', content: 'I left a blue jacket at the camp.' },
        { id: 5, sender: 'AGENCY', content: 'Found it. You can collect it at the agency.' },
      ],
    },
  ];

  readonly loyalty: LoyaltyAccount[] = [
    { userId: CLIENT, points: 213 },
    { userId: LEILA, points: 145 },
    { userId: KARIM, points: 470 },
  ];

  readonly promos: PromoCode[] = [
    { code: 'SEA10', discountPct: 10, expiresAt: inDays(60, 23, 59), active: true },
    { code: 'DUNES20', discountPct: 20, expiresAt: inDays(20, 23, 59), active: true },
    { code: 'SUMMER15', discountPct: 15, expiresAt: inDays(-90, 23, 59), active: true },
  ];

  readonly users: UserProfile[] = (
    [
      [CLIENT, 'client1@margarita.tn', 'Client1', 'Test', '+216 20 123 456', 'Ariana'],
      [AGENT, 'agent1@margarita.tn', 'Agent1', 'Test', null, null],
      [ADMIN, 'admin1@margarita.tn', 'Admin1', 'Test', null, null],
      [LEILA, 'leila@example.com', 'Leila', 'Trabelsi', '+216 55 987 654', 'Sousse'],
      [KARIM, 'karim@example.com', 'Karim', 'Jaziri', '+216 98 456 123', 'La Marsa'],
    ] as [string, string, string, string, string | null, string | null][]
  ).map(([userId, email, firstName, lastName, phone, address], i) => ({
    id: i + 1,
    userId,
    email,
    firstName,
    lastName,
    phone,
    address,
    createdAt: inDays(-60 + i * 7),
  }));

  constructor() {
    for (const offer of this.offers) {
      const ratings = this.reviews.filter((r) => r.offerId === offer.id).map((r) => r.rating);
      offer.reviewCount = ratings.length;
      offer.averageRating = ratings.length
        ? ratings.reduce((sum, rating) => sum + rating, 0) / ratings.length
        : null;
      offer.bookingCount = this.bookings.filter(
        (b) => b.offerId === offer.id && b.status === 'COMPLETED',
      ).length;
    }
  }

  nextId(list: { id: number }[]): number {
    return Math.max(0, ...list.map((item) => item.id)) + 1;
  }

  nameOf(userId: string): string {
    const user = this.users.find((u) => u.userId === userId);
    return user ? `${user.firstName} ${user.lastName}` : 'Unknown user';
  }

  private city(name: string): Destination {
    return this.destinations.find((d) => d.city === name)!;
  }
}
