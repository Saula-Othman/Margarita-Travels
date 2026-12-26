import { Component, Injectable, inject, signal } from '@angular/core';
import { Icon } from './icon';

interface Toast {
  id: number;
  text: string;
  error: boolean;
}

/** Short message at the bottom of the screen: toast.success('Offer saved'). */
@Injectable({ providedIn: 'root' })
export class ToastService {
  private nextId = 0;
  readonly toasts = signal<Toast[]>([]);

  success(text: string): void {
    this.show(text, false);
  }

  /** Accepts a text or an API error ({ status, message }). */
  error(error: string | { message?: string }): void {
    const text = typeof error === 'string' ? error : error.message;
    this.show(text || 'The server did not answer. Try again in a moment.', true);
  }

  dismiss(id: number): void {
    this.toasts.update((list) => list.filter((t) => t.id !== id));
  }

  private show(text: string, error: boolean): void {
    const id = this.nextId++;
    this.toasts.update((list) => [...list, { id, text, error }]);
    setTimeout(() => this.dismiss(id), error ? 7000 : 4000);
  }
}

@Component({
  selector: 'app-toasts',
  imports: [Icon],
  template: `
    <div class="list" role="status" aria-live="polite">
      @for (toast of service.toasts(); track toast.id) {
        <div
          class="toast"
          [class.is-error]="toast.error"
          animate.enter="tag-in"
          animate.leave="tag-out"
        >
          <span class="hole"></span>
          <app-icon [name]="toast.error ? 'triangle-alert' : 'circle-check'" />
          <span>{{ toast.text }}</span>
          <button type="button" aria-label="Close message" (click)="service.dismiss(toast.id)">
            <app-icon name="x" [size]="18" />
          </button>
        </div>
      }
    </div>
  `,
  styles: `
    .list {
      position: fixed;
      inset: auto 1rem 1rem;
      z-index: 50;
      display: grid;
      justify-items: center;
      gap: 0.5rem;
      pointer-events: none;
    }
    .toast {
      display: flex;
      align-items: center;
      gap: 0.625rem;
      max-width: 34rem;
      padding: 0.5rem 0.5rem 0.5rem 1.125rem;
      background: var(--ink);
      color: var(--white);
      font-weight: 550;
      pointer-events: auto;
      transform-origin: 1.5rem 50%;
      /* cut like a luggage tag */
      clip-path: polygon(14px 0, 100% 0, 100% 100%, 14px 100%, 0 calc(100% - 14px), 0 14px);
      border-radius: 0 10px 10px 0;
    }
    .hole {
      flex: none;
      width: 11px;
      height: 11px;
      border: 2px solid var(--sun);
      border-radius: 50%;
      background: var(--white);
    }
    .is-error {
      background: var(--danger);
    }
    .tag-in {
      animation: tag-in 0.6s var(--spring);
    }
    .tag-out {
      animation: tag-out 0.25s ease-in forwards;
    }
    @keyframes tag-in {
      from {
        opacity: 0;
        transform: translateY(3rem) rotate(-9deg);
      }
    }
    @keyframes tag-out {
      to {
        opacity: 0;
        transform: translateY(1.5rem) rotate(4deg);
      }
    }
    button {
      display: grid;
      place-items: center;
      width: 2.25rem;
      height: 2.25rem;
      border: 0;
      background: none;
      color: inherit;
      cursor: pointer;
    }
  `,
})
export class Toasts {
  protected readonly service = inject(ToastService);
}
