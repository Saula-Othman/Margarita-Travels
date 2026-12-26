import { Component, inject, signal } from '@angular/core';
import { Badge } from '../../shared/ui/badge';
import { Citrus, FRUITS, Fruit } from '../../shared/ui/citrus';
import { Confirm } from '../../shared/ui/confirm';
import { Empty } from '../../shared/ui/empty';
import { Flaps } from '../../shared/ui/flaps';
import { Icon } from '../../shared/ui/icon';
import { ICONS, IconName } from '../../shared/ui/icons';
import { LiveScene } from '../../shared/ui/live-scene';
import { Modal } from '../../shared/ui/modal';
import { Pagination } from '../../shared/ui/pagination';
import { STOPS } from '../../shared/ui/places';
import { RouteLine } from '../../shared/ui/route-line';
import { Scene } from '../../shared/ui/scene';
import { RatingInput, Stars } from '../../shared/ui/stars';
import { ToastService } from '../../shared/ui/toast';

/** Page for the team: every shared part, ready to copy. Not linked from the site. */
@Component({
  selector: 'app-ui-kit',
  imports: [
    Badge,
    Citrus,
    Confirm,
    Empty,
    Flaps,
    Icon,
    LiveScene,
    Modal,
    Pagination,
    RouteLine,
    Scene,
    Stars,
    RatingInput,
  ],
  templateUrl: './ui-kit.html',
  styleUrl: './ui-kit.scss',
})
export class UiKit {
  protected readonly toast = inject(ToastService);
  protected readonly icons = Object.keys(ICONS) as IconName[];
  protected readonly colors = [
    'ink',
    'ink-soft',
    'sea',
    'sky',
    'sky-pale',
    'mist',
    'sun',
    'sun-pale',
    'lime',
    'lime-pale',
    'guava',
    'guava-pale',
    'ok',
    'warn',
    'danger',
    'line',
  ];
  protected readonly statuses = [
    'PENDING',
    'CONFIRMED',
    'CANCELLED',
    'COMPLETED',
    'PAID',
    'REFUNDED',
    'OPEN',
    'IN_PROGRESS',
    'CLOSED',
    'ACTIVE',
    'EXPIRED',
  ];
  protected readonly fruits = Object.keys(FRUITS) as Fruit[];
  /** Carthage is not in the list: it shows what a new city looks like. */
  protected readonly cities = [...STOPS.map((s) => s.city), 'Carthage'];
  protected readonly city = signal('Tozeur');
  protected readonly modalOpen = signal(false);
  protected readonly confirmOpen = signal(false);
  protected readonly page = signal(2);
  protected readonly rating = signal(3);
}
