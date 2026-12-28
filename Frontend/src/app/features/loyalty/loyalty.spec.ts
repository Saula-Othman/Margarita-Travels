import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { of } from 'rxjs';
import { authInterceptor } from '../../core/api/api';
import { AuthService } from '../../core/auth/auth.service';
import { ToastService } from '../../shared/ui/toast';
import { LoyaltyService } from './loyalty.service';
import { PromoRequest } from './loyalty.models';

const BASE = 'http://localhost:8080/loyalty-promotions';

describe('loyalty through the gateway', () => {
  let service: LoyaltyService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
        { provide: AuthService, useValue: { accessToken: () => of('my-token') } },
      ],
    });
    service = TestBed.inject(LoyaltyService);
    http = TestBed.inject(HttpTestingController);
  });

  const request: PromoRequest = {
    code: 'SUMMER26',
    discountPct: 15,
    expiresAt: '2030-06-30T23:59:59Z',
  };

  it('reads the points of the signed-in user from the token, never from an id', () => {
    let points = -1;
    service.account('someone-else').subscribe((a) => (points = a.points));
    const call = http.expectOne(`${BASE}/loyalty/me`);
    expect(call.request.headers.get('Authorization')).toBe('Bearer my-token');
    call.flush({ userId: 'u1', points: 25 });
    expect(points).toBe(25);
  });

  it('lists the promo codes with the token', () => {
    let codes = 0;
    service.promos().subscribe((p) => (codes = p.length));
    const call = http.expectOne(`${BASE}/promos`);
    expect(call.request.method).toBe('GET');
    call.flush([
      { code: 'B', discountPct: 5, expiresAt: '2030-01-01T00:00:00Z', active: true },
      { code: 'A', discountPct: 10, expiresAt: '2030-01-01T00:00:00Z', active: true },
    ]);
    expect(codes).toBe(2);
  });

  it('shows sample data and says it once when the server is off', async () => {
    for (const status of [503, 404]) {
      service.account('u1').subscribe();
      http.expectOne(`${BASE}/loyalty/me`).flush({ status }, { status, statusText: 'x' });
    }
    await new Promise((done) => setTimeout(done, 200));
    expect(TestBed.inject(ToastService).toasts().length).toBe(1);
  });

  it('creates a code with a POST', () => {
    service.createPromo(request).subscribe();
    const call = http.expectOne(`${BASE}/promos`);
    expect(call.request.method).toBe('POST');
    expect(call.request.body).toEqual(request);
    call.flush({ ...request, active: true });
  });

  it('never pretends to save a code when the server is off', () => {
    let message = '';
    service.createPromo(request).subscribe({ error: (e: { message: string }) => (message = e.message) });
    http.expectOne(`${BASE}/promos`).error(new ProgressEvent('error'));
    expect(message).toContain('Nothing was saved');
  });

  it('tells the user when a code already exists (409)', () => {
    let status = 0;
    service.createPromo(request).subscribe({ error: (e: { status: number }) => (status = e.status) });
    http
      .expectOne(`${BASE}/promos`)
      .flush({ message: 'Promo code SUMMER26 already exists' }, { status: 409, statusText: 'Conflict' });
    expect(status).toBe(409);
  });

  it('trims the code and checks it', () => {
    let discount = 0;
    service.validate('  summer26 ').subscribe((p) => (discount = p.discountPct));
    const call = http.expectOne(`${BASE}/promos/validate`);
    expect(call.request.body).toEqual({ code: 'summer26' });
    call.flush({ code: 'SUMMER26', discountPct: 15, expiresAt: request.expiresAt, active: true });
    expect(discount).toBe(15);
  });

  it('gives a clear message for an unknown code (404) and an expired one (410)', () => {
    const errors: { status: number; message: string }[] = [];
    for (const [status, message] of [
      [404, 'Promo code NOPE does not exist'],
      [410, 'Promo code OLD has expired'],
    ] as const) {
      service.validate('x').subscribe({ error: (e) => errors.push(e) });
      http.expectOne(`${BASE}/promos/validate`).flush({ message }, { status, statusText: 'x' });
    }
    expect(errors.map((e) => e.status)).toEqual([404, 410]);
    expect(errors[0].message).toContain('does not exist');
    expect(errors[1].message).toContain('expired');
  });
});
