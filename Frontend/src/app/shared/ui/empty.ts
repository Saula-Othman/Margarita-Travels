import { Component, input } from '@angular/core';
import { Icon } from './icon';
import { IconName } from './icons';

/** Empty list: say what is missing, and put the next action inside. */
@Component({
  selector: 'app-empty',
  imports: [Icon],
  template: `
    <app-icon [name]="icon()" [size]="28" />
    <h2>{{ heading() }}</h2>
    <p>{{ text() }}</p>
    <ng-content />
  `,
  styles: `
    :host {
      display: grid;
      justify-items: start;
      gap: 0.625rem;
      padding: 2.5rem clamp(1.25rem, 4vw, 2.5rem);
      border: 2px dashed var(--line-strong);
      border-radius: var(--r-panel);
    }
    app-icon {
      display: grid;
      place-items: center;
      width: 4rem;
      height: 4rem;
      margin-bottom: 0.375rem;
      border-radius: 50%;
      background: var(--lime);
      outline: 1.5px solid rgb(7 38 59 / 28%);
      outline-offset: -6px;
      transform: rotate(-7deg);
    }
    p {
      color: var(--ink-soft);
    }
  `,
})
export class Empty {
  readonly icon = input<IconName>('search');
  readonly heading = input.required<string>();
  readonly text = input.required<string>();
}
