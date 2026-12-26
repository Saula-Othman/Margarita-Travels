import { Component, input, model } from '@angular/core';
import { Icon } from './icon';

/** Shows a rating: <app-stars [value]="4" /> */
@Component({
  selector: 'app-stars',
  imports: [Icon],
  template: `
    <span class="sr-only">{{ value() }} out of 5</span>
    @for (n of [1, 2, 3, 4, 5]; track n) {
      <app-icon name="star" [size]="size()" [class.on]="n <= value() + 0.25" />
    }
  `,
  styles: `
    :host {
      display: inline-flex;
      gap: 2px;
      color: var(--line-strong);
    }
    .on {
      color: var(--sun);
      fill: var(--sun);
    }
    .on ::ng-deep svg {
      fill: currentColor;
    }
  `,
})
export class Stars {
  readonly value = input.required<number>();
  readonly size = input(18);
}

/** Lets the user choose a rating: <app-rating-input [(value)]="rating" /> */
@Component({
  selector: 'app-rating-input',
  imports: [Icon],
  template: `
    <fieldset>
      <legend>Your rating</legend>
      @for (n of [1, 2, 3, 4, 5]; track n) {
        <label [class.on]="n <= value()">
          <input
            type="radio"
            name="rating"
            class="sr-only"
            [value]="n"
            [checked]="n === value()"
            (change)="value.set(n)"
          />
          <span class="sr-only">{{ n }} out of 5</span>
          <app-icon name="star" [size]="30" />
        </label>
      }
    </fieldset>
  `,
  styles: `
    fieldset {
      display: flex;
      margin: 0;
      padding: 0;
      border: 0;
    }
    legend {
      padding: 0;
      font-size: var(--text-sm);
      font-weight: 600;
    }
    label {
      display: grid;
      place-items: center;
      width: 2.75rem;
      height: 2.75rem;
      color: var(--line-strong);
      cursor: pointer;
    }
    label:has(:focus-visible) {
      outline: 3px solid var(--sea);
      border-radius: 8px;
    }
    .on {
      color: var(--sun);
    }
    .on ::ng-deep svg {
      fill: currentColor;
    }
    app-icon {
      transition: transform 0.45s var(--spring);
    }
    label:hover app-icon {
      transform: scale(1.22) rotate(-12deg);
    }
    label:active app-icon {
      transform: scale(0.85);
    }
  `,
})
export class RatingInput {
  readonly value = model(0);
}
