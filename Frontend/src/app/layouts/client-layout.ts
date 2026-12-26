import { Component, computed, inject, signal } from '@angular/core';
import { NavigationEnd, Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { filter } from 'rxjs';
import { AuthService } from '../core/auth/auth.service';
import { Citrus } from '../shared/ui/citrus';
import { Icon } from '../shared/ui/icon';
import { Logo } from '../shared/ui/logo';

/** Public site: header, page, footer. */
@Component({
  selector: 'app-client-layout',
  imports: [RouterOutlet, RouterLink, RouterLinkActive, Citrus, Icon, Logo],
  templateUrl: './client-layout.html',
  styleUrl: './client-layout.scss',
  host: { '(window:scroll)': 'onScroll()' },
})
export class ClientLayout {
  protected readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  protected readonly menuOpen = signal(false);

  /** On the home page the header is glass on top of the sky, until you scroll past it. */
  private readonly url = signal(this.router.url);
  private readonly inSky = signal(true);
  protected readonly over = computed(
    () => /^\/?([?#].*)?$/.test(this.url()) && this.inSky() && !this.menuOpen(),
  );

  protected readonly links = computed(() => {
    const links = [
      { path: '/offers', label: 'Offers' },
      { path: '/transport', label: 'Transport' },
    ];
    if (this.auth.user()?.role === 'CLIENT') {
      links.push(
        { path: '/bookings', label: 'My bookings' },
        { path: '/points', label: 'Points' },
        { path: '/claims', label: 'Claims' },
      );
    }
    return links;
  });

  constructor() {
    this.router.events
      .pipe(
        filter((e) => e instanceof NavigationEnd),
        takeUntilDestroyed(),
      )
      .subscribe((e) => {
        this.menuOpen.set(false);
        this.url.set(e.urlAfterRedirects);
      });
  }

  protected onScroll(): void {
    this.inSky.set(window.scrollY < window.innerHeight * 0.72);
  }

  protected signOut(): void {
    this.auth.signOut();
    this.router.navigateByUrl('/');
  }
}
