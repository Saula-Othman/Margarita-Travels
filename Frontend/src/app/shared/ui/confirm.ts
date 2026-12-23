import { Component, input, output } from '@angular/core';
import { Modal } from './modal';

/** Asks before an action that cannot be undone. The buttons name the action, never "OK". */
@Component({
  selector: 'app-confirm',
  imports: [Modal],
  template: `
    <app-modal [heading]="heading()" [open]="open()" (closed)="cancelled.emit()">
      <p>{{ text() }}</p>
      <div class="row">
        <button type="button" class="btn btn-danger" (click)="confirmed.emit()">
          {{ action() }}
        </button>
        <button type="button" class="btn btn-line" (click)="cancelled.emit()">{{ keep() }}</button>
      </div>
    </app-modal>
  `,
  styles: `
    .row {
      margin-top: 1.5rem;
    }
  `,
})
export class Confirm {
  readonly heading = input.required<string>();
  readonly text = input.required<string>();
  readonly action = input.required<string>();
  readonly keep = input('Keep it');
  readonly open = input(false);
  readonly confirmed = output<void>();
  readonly cancelled = output<void>();
}
