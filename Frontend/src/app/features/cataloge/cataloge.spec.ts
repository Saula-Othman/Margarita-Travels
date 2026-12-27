import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { of } from 'rxjs';
import { authInterceptor } from '../../core/api/api';
import { AuthService } from '../../core/auth/auth.service';
import { DemoDb } from '../../core/demo/demo-db';
import { ToastService } from '../../shared/ui/toast';
import { Offer, OfferRequest } from './cataloge.models';
import { OfferRating } from './components/offer-rating';
import { OfferService } from './offer.service';

const OFFERS = 'http://localhost:8080/cataloge/offers';

describe('catalog through the gateway', () => {
  let service: OfferService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
        { provide: AuthService, useValue: { accessToken: () => of('my-token') } },
      ],
    });
    service = TestBed.inject(OfferService);
    http = TestBed.inject(HttpTestingController);
  });

  const request: OfferRequest = {
    title: 'New',
    type: 'TOUR',
    price: 50,
    availableSeats: 3,
    destinationId: 1,
  };

  it('sends the filters that are used, and the token', () => {
    service.search({ q: '', type: 'HOTEL', maxPrice: 900, available: false }).subscribe();
    const call = http.expectOne(`${OFFERS}?type=HOTEL&maxPrice=900`);
    expect(call.request.headers.get('Authorization')).toBe('Bearer my-token');
    call.flush([]);
  });

  it('gives the real offers to the pages that still use sample data', () => {
    const real = { id: 99, title: 'From MySQL', availableSeats: 2 } as Offer;
    service.get(99).subscribe();
    http.expectOne(`${OFFERS}/99`).flush(real);
    expect(TestBed.inject(DemoDb).offers.find((o) => o.id === 99)?.title).toBe('From MySQL');
  });

  it('shows sample data and says it once when the server is off', async () => {
    const sizes: number[] = [];
    for (const status of [503, 404]) {
      service.search().subscribe((offers) => sizes.push(offers.length));
      http.expectOne(OFFERS).flush({ status }, { status, statusText: 'x' });
    }
    await new Promise((done) => setTimeout(done, 200));
    expect(sizes).toEqual([17, 17]);
    expect(TestBed.inject(ToastService).toasts().length).toBe(1);
  });

  it('never pretends to save', () => {
    let message = '';
    const error = (e: { message: string }) => (message = e.message);
    service.create(request).subscribe({ error });
    http.expectOne(OFFERS).error(new ProgressEvent('error'));
    expect(message).toContain('Nothing was saved');

    service.update(1, request).subscribe({ error });
    http
      .expectOne(`${OFFERS}/1`)
      .flush({ message: 'Only the agent who created it' }, { status: 403, statusText: 'x' });
    expect(message).toBe('Only the agent who created it');
  });

  it('keeps "not found" different from "server off"', () => {
    let status = 0;
    service.get(12345).subscribe({ error: (e) => (status = e.status) });
    http
      .expectOne(`${OFFERS}/12345`)
      .flush({ message: 'Offer 12345 not found' }, { status: 404, statusText: 'x' });
    expect(status).toBe(404);
  });

  it('shows the rating and hides it for a new offer', async () => {
    const card = TestBed.createComponent(OfferRating);
    const offer = { averageRating: 4.62, reviewCount: 12, bookingCount: 1 } as Offer;
    card.componentRef.setInput('offer', offer);
    await card.whenStable();
    expect(card.nativeElement.textContent).toContain('4.6(12 reviews)');
    expect(card.nativeElement.textContent).toContain('Booked once');

    card.componentRef.setInput('offer', { ...offer, averageRating: null, bookingCount: 0 });
    await card.whenStable();
    expect(card.nativeElement.textContent.trim()).toBe('');
  });
});
