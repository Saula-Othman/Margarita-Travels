import { Component, inject, input, isDevMode, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { AuthService } from '../../../core/auth/auth.service';
import { KEYCLOAK } from '../../../core/auth/keycloak.config';
import { Icon } from '../../../shared/ui/icon';
import { LiveScene } from '../../../shared/ui/live-scene';
import { STOPS, stopAt, tunisHour } from '../../../shared/ui/places';

@Component({
  selector: 'app-sign-in',
  imports: [ReactiveFormsModule, Icon, LiveScene],
  templateUrl: './sign-in.html',
  styleUrl: './sign-in.scss',
})
export class SignIn {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  /** Page to open after signing in */
  readonly next = input<string>();
  /** Added by Keycloak when it sends a new user back here */
  readonly code = input<string>();

  /** The test accounts are never shown in the final version (npm run build). */
  protected readonly testing = isDevMode();
  protected readonly showPassword = signal(false);
  /** The shade of the window goes down while a hidden password is typed. */
  protected readonly typing = signal(false);
  /** What you see from your seat depends on the time in Tunis. */
  protected readonly view = STOPS[stopAt(tunisHour())].city;
  protected readonly sending = signal(false);
  protected readonly error = signal('');

  protected readonly form = inject(NonNullableFormBuilder).group({
    username: ['', Validators.required],
    password: ['', Validators.required],
  });

  /** Keycloak has the page that creates an account. New accounts get the role CLIENT. */
  protected readonly registerUrl = `${KEYCLOAK.url}/registrations?${new URLSearchParams({
    client_id: KEYCLOAK.clientId,
    response_type: 'code',
    scope: 'openid',
    redirect_uri: `${location.origin}/sign-in`,
  })}`;

  protected signIn(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.error.set('');
    this.sending.set(true);
    const { username, password } = this.form.getRawValue();
    this.auth.signIn(username.trim(), password).subscribe({
      next: () => this.router.navigateByUrl(this.destination()),
      error: (message: string) => {
        this.sending.set(false);
        this.error.set(message);
        this.form.controls.password.reset();
      },
    });
  }

  /** The page asked for before signing in, if this role can open it. If not, the panel of the role. */
  private destination(): string {
    const next = this.next();
    // only addresses of this site: never follow a link to another one
    const inside = next?.startsWith('/') && !next.startsWith('//');
    const forStaff = next?.startsWith('/admin') ?? false;
    return inside && forStaff === this.auth.isStaff() ? next! : this.auth.panel().path;
  }
}
