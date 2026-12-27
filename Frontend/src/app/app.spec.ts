import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { routes } from './app.routes';
import { AuthService } from './core/auth/auth.service';
import { KEYCLOAK } from './core/auth/keycloak.config';

/** A token with the same claims as Keycloak, without a real signature. */
function token(claims: object): string {
  return `header.${btoa(JSON.stringify(claims))}.signature`;
}

describe('sign-in and access by role', () => {
  let auth: AuthService;
  let http: HttpTestingController;
  let harness: RouterTestingHarness | undefined;

  beforeEach(() => {
    sessionStorage.clear();
    harness = undefined;
    TestBed.configureTestingModule({
      providers: [provideRouter(routes), provideHttpClient(), provideHttpClientTesting()],
    });
    auth = TestBed.inject(AuthService);
    http = TestBed.inject(HttpTestingController);
  });

  function signIn(...roles: string[]): string | undefined {
    let error: string | undefined;
    auth.signIn('someone', 'secret').subscribe({ error: (e) => (error = e) });
    http.expectOne(`${KEYCLOAK.url}/token`).flush({
      access_token: token({ sub: 'id-1', given_name: 'Test', realm_access: { roles } }),
      refresh_token: token({ exp: Date.now() / 1000 + 1800 }),
    });
    return error;
  }

  async function open(url: string): Promise<string> {
    harness ??= await RouterTestingHarness.create();
    await harness.navigateByUrl(url);
    return TestBed.inject(Router).url;
  }

  it('refuses a wrong password', () => {
    let error = '';
    auth.signIn('client1', 'wrong').subscribe({ error: (e) => (error = e) });
    const request = http.expectOne(`${KEYCLOAK.url}/token`);
    // with JSON, Keycloak refuses the call
    expect(request.request.headers.get('Content-Type')).toBe('application/x-www-form-urlencoded');
    request.flush({}, { status: 401, statusText: 'Unauthorized' });
    expect(error).toBe('Wrong username or password.');
    expect(auth.user()).toBeNull();
  });

  it('renews the token before it ends, once for all the calls', () => {
    signIn('CLIENT'); // this token has no end date, so it counts as ended
    const received: (string | null)[] = [];
    auth.accessToken().subscribe((t) => received.push(t));
    auth.accessToken().subscribe((t) => received.push(t));
    const renewed = token({
      sub: 'id-1',
      exp: Date.now() / 1000 + 300,
      realm_access: { roles: ['CLIENT'] },
    });
    const call = http.expectOne(`${KEYCLOAK.url}/token`);
    expect(call.request.body).toContain('grant_type=refresh_token');
    call.flush({
      access_token: renewed,
      refresh_token: token({ exp: Date.now() / 1000 + 1800 }),
    });
    auth.accessToken().subscribe((t) => received.push(t));
    expect(received).toEqual([renewed, renewed, renewed]);
  });

  it('signs out when Keycloak ended the session', () => {
    signIn('CLIENT');
    auth.accessToken().subscribe();
    http.expectOne(`${KEYCLOAK.url}/token`).flush({}, { status: 400, statusText: 'Bad Request' });
    expect(auth.user()).toBeNull();
  });

  it('takes the strongest role of the account', () => {
    signIn('CLIENT', 'ADMIN');
    expect(auth.user()?.role).toBe('ADMIN');
  });

  it('refuses an account without role', () => {
    expect(signIn('offline_access')).toContain('no role');
    expect(auth.user()).toBeNull();
  });

  it('sends a visitor to the sign-in page and remembers the page', async () => {
    expect(await open('/bookings')).toBe('/sign-in?next=%2Fbookings');
  });

  it('sends each role to its own panel', async () => {
    signIn('CLIENT');
    expect(await open('/sign-in')).toBe('/bookings');
    expect(await open('/admin/offers')).toBe('/bookings');
    signIn('AGENT');
    expect(await open('/sign-in')).toBe('/admin');
    expect(await open('/admin/users')).toBe('/admin');
  });

  it('opens every back office page for an admin', async () => {
    signIn('ADMIN');
    for (const page of [
      '',
      '/offers',
      '/destinations',
      '/transport',
      '/payments',
      '/reviews',
      '/claims',
      '/promos',
      '/users',
    ]) {
      expect(await open(`/admin${page}`)).toBe(`/admin${page}`);
    }
  });
});
