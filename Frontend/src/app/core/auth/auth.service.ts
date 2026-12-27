import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Observable, catchError, finalize, map, of, shareReplay, throwError } from 'rxjs';
import { KEYCLOAK } from './keycloak.config';

export type Role = 'CLIENT' | 'AGENT' | 'ADMIN';

export interface SessionUser {
  /** Keycloak ID (claim "sub"). The other services store it as userId. */
  userId: string;
  firstName: string;
  lastName: string;
  email: string;
  role: Role;
}

/** Answer of Keycloak after a sign-in. */
interface Tokens {
  access_token: string;
  refresh_token: string;
}

/** Where each role arrives after signing in. */
export const PANELS: Record<Role, { path: string; label: string }> = {
  CLIENT: { path: '/bookings', label: 'My bookings' },
  AGENT: { path: '/admin', label: 'Agent panel' },
  ADMIN: { path: '/admin', label: 'Admin panel' },
};

/** Strongest role first: a user can have several. */
const ROLES: Role[] = ['ADMIN', 'AGENT', 'CLIENT'];
const STORAGE_KEY = 'margarita-tokens';
/** Keycloak reads forms, not JSON. */
const FORM = { headers: { 'Content-Type': 'application/x-www-form-urlencoded' } };

/** Reads the content of a token. The signature is checked by the gateway and the services, not here. */
function decode(token: string): Record<string, any> {
  const base64 = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/');
  const bytes = Uint8Array.from(atob(base64), (char) => char.charCodeAt(0));
  return JSON.parse(new TextDecoder().decode(bytes));
}

/** Username and password are checked by Keycloak. The role comes from its token. */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private tokens: Tokens | null = null;
  private refreshing: Observable<string | null> | null = null;
  private readonly current = signal<SessionUser | null>(null);

  readonly user = this.current.asReadonly();
  readonly isStaff = computed(
    () => this.current()?.role === 'AGENT' || this.current()?.role === 'ADMIN',
  );
  readonly isAdmin = computed(() => this.current()?.role === 'ADMIN');
  readonly panel = computed(() => PANELS[this.current()?.role ?? 'CLIENT']);

  constructor() {
    this.restore();
  }

  /** The error is a sentence for the user. */
  signIn(username: string, password: string): Observable<SessionUser> {
    const body = new URLSearchParams({
      grant_type: 'password',
      client_id: KEYCLOAK.clientId,
      scope: 'openid',
      username,
      password,
    });
    return this.http.post<Tokens>(`${KEYCLOAK.url}/token`, body.toString(), FORM).pipe(
      map((tokens) => this.open(tokens)),
      catchError((error) => throwError(() => this.explain(error))),
    );
  }

  signOut(): void {
    if (this.tokens) {
      const body = new URLSearchParams({
        client_id: KEYCLOAK.clientId,
        refresh_token: this.tokens.refresh_token,
      });
      // closes the session in Keycloak too; if it does not answer, the user is still signed out here
      this.http
        .post(`${KEYCLOAK.url}/logout`, body.toString(), FORM)
        .subscribe({ error: () => undefined });
    }
    this.tokens = null;
    this.current.set(null);
    this.store();
  }

  /** ID of the signed-in user. Use it only on pages protected by requireRole(). */
  userId(): string {
    return this.current()?.userId ?? '';
  }

  /** Token for the gateway, renewed when it is about to end. null for a visitor. */
  accessToken(): Observable<string | null> {
    if (!this.tokens) {
      return of(null);
    }
    if (decode(this.tokens.access_token)['exp'] * 1000 > Date.now() + 10_000) {
      return of(this.tokens.access_token);
    }
    // several calls at the same time share one renewal
    this.refreshing ??= this.renew(this.tokens.refresh_token).pipe(
      finalize(() => (this.refreshing = null)),
      shareReplay(1),
    );
    return this.refreshing;
  }

  private renew(refreshToken: string): Observable<string | null> {
    const body = new URLSearchParams({
      grant_type: 'refresh_token',
      client_id: KEYCLOAK.clientId,
      refresh_token: refreshToken,
    });
    return this.http.post<Tokens>(`${KEYCLOAK.url}/token`, body.toString(), FORM).pipe(
      map((tokens) => {
        this.open(tokens);
        return tokens.access_token;
      }),
      catchError(() => {
        // Keycloak ended the session
        this.tokens = null;
        this.current.set(null);
        this.store();
        return of(null);
      }),
    );
  }

  private open(tokens: Tokens): SessionUser {
    const claims = decode(tokens.access_token);
    const roles: string[] = claims['realm_access']?.roles ?? [];
    const role = ROLES.find((r) => roles.includes(r));
    if (!role) {
      throw new Error('This account has no role yet. Ask an admin to give it one.');
    }
    const user: SessionUser = {
      userId: claims['sub'],
      firstName: claims['given_name'] ?? claims['preferred_username'],
      lastName: claims['family_name'] ?? '',
      email: claims['email'] ?? '',
      role,
    };
    this.tokens = tokens;
    this.current.set(user);
    this.store();
    return user;
  }

  private explain(error: unknown): string {
    if (!(error instanceof HttpErrorResponse)) {
      return (error as Error).message;
    }
    if (error.status === 0) {
      return 'The sign-in server does not answer. Start it with "docker compose up -d keycloak", then try again.';
    }
    if (error.status === 401) {
      return 'Wrong username or password.';
    }
    return 'Keycloak refused this account. Check in Keycloak that it is enabled and complete.';
  }

  /** The session lives until the tab is closed, or until Keycloak ends it. */
  private restore(): void {
    try {
      const tokens: Tokens | null = JSON.parse(sessionStorage.getItem(STORAGE_KEY) ?? 'null');
      if (tokens && decode(tokens.refresh_token)['exp'] * 1000 > Date.now()) {
        this.open(tokens);
      }
    } catch {
      // nothing saved, or not readable: the user signs in again
    }
  }

  private store(): void {
    try {
      if (this.tokens) {
        sessionStorage.setItem(STORAGE_KEY, JSON.stringify(this.tokens));
      } else {
        sessionStorage.removeItem(STORAGE_KEY);
      }
    } catch {
      // private browsing: the user signs in again after a refresh
    }
  }
}
