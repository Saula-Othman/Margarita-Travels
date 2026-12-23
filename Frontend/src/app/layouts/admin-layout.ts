import { Component, computed, inject, signal } from '@angular/core';
import { NavigationEnd, Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { filter } from 'rxjs';
import { AuthService } from '../core/auth/auth.service';
import { Icon } from '../shared/ui/icon';
import { IconName } from '../shared/ui/icons';
import { Logo } from '../shared/ui/logo';

interface AdminLink {
  path: string;
  label: string;
  icon: IconName;
  adminOnly?: boolean;
}

/** Back office for agents and admins: side menu and page. */
@Component({
  selector: 'app-admin-layout',
  imports: [RouterOutlet, RouterLink, RouterLinkActive, Icon, Logo],
  templateUrl: './admin-layout.html',
  styleUrl: './admin-layout.scss',
})
export class AdminLayout {
  protected readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  protected readonly menuOpen = signal(false);

  private readonly allLinks: AdminLink[] = [
    { path: '/admin', label: 'Dashboard', icon: 'layout-dashboard' },
    { path: '/admin/offers', label: 'Offers', icon: 'palmtree' },
    { path: '/admin/destinations', label: 'Destinations', icon: 'map-pin' },
    { path: '/admin/transport', label: 'Transport', icon: 'bus' },
    { path: '/admin/bookings', label: 'Bookings', icon: 'ticket' },
    { path: '/admin/cancellation-policies', label: 'Cancellation', icon: 'refresh-ccw' },
    { path: '/admin/payments', label: 'Payments', icon: 'credit-card' },
    { path: '/admin/reviews', label: 'Reviews', icon: 'star' },
    { path: '/admin/claims', label: 'Claims', icon: 'message-circle' },
    { path: '/admin/promos', label: 'Promo codes', icon: 'tag', adminOnly: true },
    { path: '/admin/users', label: 'Users', icon: 'users', adminOnly: true },
  ];
  protected readonly links = computed(() =>
    this.allLinks.filter((l) => !l.adminOnly || this.auth.isAdmin()),
  );

  constructor() {
    this.router.events
      .pipe(
        filter((e) => e instanceof NavigationEnd),
        takeUntilDestroyed(),
      )
      .subscribe(() => this.menuOpen.set(false));
  }

  protected signOut(): void {
    this.auth.signOut();
    this.router.navigateByUrl('/');
  }
}
