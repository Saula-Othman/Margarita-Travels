import { TestBed } from '@angular/core/testing';
import { firstValueFrom } from 'rxjs';
import { AuthService } from '../../core/auth/auth.service';
import { DemoDb } from '../../core/demo/demo-db';
import { BookingService } from './booking.service';
import { policyLabel, today } from './refund';

const CLIENT = '11111111-1111-4111-8111-111111111111';

describe('bookings with sample data', () => {
  let service: BookingService;
  let db: DemoDb;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [{ provide: AuthService, useValue: { userId: () => CLIENT } }],
    });
    service = TestBed.inject(BookingService);
    db = TestBed.inject(DemoDb);
  });

  const request = (startDate: string) => ({
    offerId: 1,
    travelers: [{ fullName: 'Sami Ben Ali', age: 31 }],
    startDate,
    cancellationPolicyId: 2,
  });

  it('describes a policy', () => {
    expect(policyLabel({ id: 1, deadlineHours: 72, refundPercent: 50 })).toBe(
      '50% back until 3 days before',
    );
    expect(policyLabel({ id: 1, deadlineHours: 24, refundPercent: 25 })).toBe(
      '25% back until 24 hours before',
    );
  });

  it('refuses a date in the past', async () => {
    await expect(firstValueFrom(service.create(request('2020-01-01')))).rejects.toMatchObject({
      status: 400,
    });
  });

  it('refunds nothing when the booking is not paid, and gives the seats back', async () => {
    const seats = db.offers[0].availableSeats;
    const booking = await firstValueFrom(service.create(request('2099-01-01')));
    expect(db.offers[0].availableSeats).toBe(seats - 1);
    const cancelled = await firstValueFrom(service.cancel(booking.id));
    expect(cancelled.refundAmount).toBe(0);
    expect(db.offers[0].availableSeats).toBe(seats);
  });

  it('refunds a part of the amount really paid, before the deadline only', async () => {
    const booking = db.bookings.find((b) => b.id === 102)!;
    booking.cancellationPolicyId = 2;
    db.payments.find((p) => p.bookingId === 102)!.amount = 1161;
    expect((await firstValueFrom(service.cancel(102))).refundAmount).toBe(580.5);

    booking.status = 'CONFIRMED';
    booking.startDate = today();
    expect((await firstValueFrom(service.cancel(102))).refundAmount).toBe(0);
  });

  it('completes only a paid trip that has started', async () => {
    await expect(firstValueFrom(service.complete(103))).rejects.toMatchObject({ status: 409 });
    await expect(firstValueFrom(service.complete(102))).rejects.toMatchObject({ status: 409 });
    expect((await firstValueFrom(service.complete(106))).status).toBe('COMPLETED');
  });

  it('protects a policy used by a booking', async () => {
    const change = { deadlineHours: 48, refundPercent: 40 };
    await expect(firstValueFrom(service.updatePolicy(1, change))).rejects.toMatchObject({
      status: 409,
    });
    await expect(firstValueFrom(service.deletePolicy(1))).rejects.toMatchObject({ status: 409 });

    const policy = await firstValueFrom(service.createPolicy(change));
    await firstValueFrom(service.deletePolicy(policy.id));
    expect(db.cancellationPolicies.some((p) => p.id === policy.id)).toBe(false);
  });
});
