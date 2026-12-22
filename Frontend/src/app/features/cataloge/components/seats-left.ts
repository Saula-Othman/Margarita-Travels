import { Component, input } from '@angular/core';

/** "14 seats left", in orange from 5 seats down. */
@Component({
  selector: 'app-seats-left',
  template: `
    @if (seats() === 0) {
      <span class="muted">Sold out</span>
    } @else {
      <span [class]="seats() <= 5 ? 'scarce' : 'muted'"
        >{{ seats() }} {{ seats() === 1 ? 'seat' : 'seats' }} left</span
      >
    }
  `,
  styles: `
    :host {
      font-size: var(--text-sm);
      white-space: nowrap;
    }
  `,
})
export class SeatsLeft {
  readonly seats = input.required<number>();
}
