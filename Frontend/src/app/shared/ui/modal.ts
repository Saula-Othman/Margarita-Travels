import { Component, ElementRef, effect, input, output, viewChild } from '@angular/core';
import { Icon } from './icon';

/**
 * Popup window. The browser handles the Escape key and the keyboard focus.
 * <app-modal heading="New offer" [open]="open()" (closed)="open.set(false)"> ... </app-modal>
 */
@Component({
  selector: 'app-modal',
  imports: [Icon],
  template: `
    <dialog
      #dialog
      [attr.aria-label]="heading()"
      (close)="closed.emit()"
      (click)="onBackdrop($event)"
    >
      @if (open()) {
        <div class="box">
          <header>
            <h2>{{ heading() }}</h2>
            <button type="button" class="icon-btn" aria-label="Close" (click)="dialog.close()">
              <app-icon name="x" />
            </button>
          </header>
          <ng-content />
        </div>
      }
    </dialog>
  `,
  styles: `
    dialog {
      width: min(36rem, calc(100vw - 2rem));
      max-height: calc(100dvh - 2rem);
      padding: 0;
      border: 0;
      border-radius: var(--r-panel);
      color: inherit;
      box-shadow: 0 30px 70px rgb(4 16 38 / 40%);
    }
    dialog[open] {
      animation: rise 0.45s var(--spring);
    }
    dialog::backdrop {
      background: rgb(4 16 38 / 0.62);
      animation: dim 0.25s;
    }
    @keyframes rise {
      from {
        opacity: 0;
        transform: translateY(2.5rem) scale(0.96);
      }
    }
    @keyframes dim {
      from {
        opacity: 0;
      }
    }
    .box {
      padding: 1.25rem 1.75rem 1.75rem;
    }
    header {
      display: flex;
      align-items: center;
      justify-content: space-between;
      margin-bottom: 1rem;
    }
  `,
})
export class Modal {
  readonly heading = input.required<string>();
  readonly open = input(false);
  readonly closed = output<void>();
  private readonly dialog = viewChild.required<ElementRef<HTMLDialogElement>>('dialog');

  constructor() {
    effect(() => {
      const element = this.dialog().nativeElement;
      if (this.open() && !element.open) {
        element.showModal();
      } else if (!this.open() && element.open) {
        element.close();
      }
    });
  }

  protected onBackdrop(event: MouseEvent): void {
    if (event.target === this.dialog().nativeElement) {
      this.dialog().nativeElement.close();
    }
  }
}
