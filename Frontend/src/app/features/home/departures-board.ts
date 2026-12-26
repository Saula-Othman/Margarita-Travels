import { DatePipe } from '@angular/common';
import {
  Component,
  DestroyRef,
  ElementRef,
  afterNextRender,
  computed,
  inject,
  signal,
} from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { Flaps } from '../../shared/ui/flaps';
import { Icon } from '../../shared/ui/icon';
import { TRANSPORT_MODES, Transportation } from '../cataloge/cataloge.models';
import { TransportationService } from '../cataloge/transportation.service';

const ROWS = 5;

/** The next departures, on the board of an old airport. The flaps turn when the board comes on screen. */
@Component({
  selector: 'app-departures-board',
  imports: [DatePipe, Flaps, Icon, RouterLink],
  template: `
    <div class="head">
      <h2 class="title-lg">Next departures</h2>
      <button type="button" class="btn btn-lime" (click)="next()">
        <app-icon name="refresh-ccw" />Show {{ page() + 1 < pages() ? 'later' : 'first' }} trips
      </button>
    </div>
    <div class="board">
      <table>
        <thead>
          <tr>
            <th scope="col">Day</th>
            <th scope="col">Time</th>
            <th scope="col">To</th>
            <th scope="col" class="wide">From</th>
            <th scope="col" class="wide">With</th>
            <th scope="col" class="end">TND</th>
            <th scope="col" class="mid">Seats</th>
          </tr>
        </thead>
        <tbody>
          @for (trip of rows(); track $index) {
            @let wait = $index * 130;
            <tr>
              <td>
                <app-flaps
                  [text]="(trip.departureTime | date: 'EEE')!"
                  [length]="3"
                  [on]="on()"
                  [delay]="wait"
                />
              </td>
              <td class="sun">
                <app-flaps
                  [text]="(trip.departureTime | date: 'HH:mm')!"
                  [length]="5"
                  [on]="on()"
                  [delay]="wait + 60"
                />
              </td>
              <td>
                <a
                  routerLink="/transport"
                  [queryParams]="{
                    departureId: trip.departureDestination.id,
                    arrivalId: trip.arrivalDestination.id,
                  }"
                >
                  <app-icon [name]="icon(trip)" [size]="20" />
                  <app-flaps
                    [text]="trip.arrivalDestination.city"
                    [length]="9"
                    [on]="on()"
                    [delay]="wait + 120"
                  />
                </a>
              </td>
              <td class="wide">
                <app-flaps
                  [text]="trip.departureDestination.city"
                  [length]="8"
                  [on]="on()"
                  [delay]="wait + 180"
                />
              </td>
              <td class="wide">
                <app-flaps
                  [text]="short(trip.company)"
                  [length]="10"
                  [on]="on()"
                  [delay]="wait + 240"
                />
              </td>
              <td class="end">
                <app-flaps [text]="price(trip)" [length]="4" [on]="on()" [delay]="wait + 300" />
              </td>
              <td class="mid" [class.sun]="trip.availableSeats > 0 && trip.availableSeats <= 5">
                <app-flaps
                  [text]="trip.availableSeats ? trip.availableSeats + ' LEFT' : 'FULL'"
                  [length]="7"
                  [on]="on()"
                  [delay]="wait + 360"
                />
              </td>
            </tr>
          }
        </tbody>
      </table>
    </div>
  `,
  styleUrl: './departures-board.scss',
})
export class DeparturesBoard {
  private readonly trips = toSignal(
    inject(TransportationService).search({ departureAfter: new Date().toISOString() }),
    { initialValue: [] },
  );
  protected readonly page = signal(0);
  protected readonly pages = computed(() => Math.max(1, Math.ceil(this.trips().length / ROWS)));
  protected readonly rows = computed(() =>
    this.trips().slice(this.page() * ROWS, (this.page() + 1) * ROWS),
  );
  protected readonly on = signal(false);

  constructor() {
    const host = inject<ElementRef<HTMLElement>>(ElementRef).nativeElement;
    const destroyRef = inject(DestroyRef);
    afterNextRender(() => {
      const observer = new IntersectionObserver(
        ([entry]) => {
          if (entry.isIntersecting) {
            this.on.set(true);
            observer.disconnect();
          }
        },
        { threshold: 0.35 },
      );
      observer.observe(host);
      destroyRef.onDestroy(() => observer.disconnect());
    });
  }

  protected next(): void {
    this.page.update((p) => (p + 1) % this.pages());
  }

  protected icon(trip: Transportation) {
    return TRANSPORT_MODES.find((m) => m.value === trip.mode)!.icon;
  }

  /** Whole words only: "Tunisair Express" does not fit on ten flaps, "Tunisair" does. */
  protected short(company: string): string {
    let text = '';
    for (const word of company.split(' ')) {
      if ((text + ' ' + word).trim().length > 10) break;
      text = `${text} ${word}`.trim();
    }
    return text || company;
  }

  protected price(trip: Transportation): string {
    return String(Math.round(trip.price)).padStart(4);
  }
}
