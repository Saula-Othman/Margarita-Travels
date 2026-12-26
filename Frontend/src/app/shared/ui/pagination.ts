import { Component, computed, input, model } from '@angular/core';
import { Icon } from './icon';

/** <app-pagination [total]="items().length" [pageSize]="9" [(page)]="page" />. The first page is 1. */
@Component({
  selector: 'app-pagination',
  imports: [Icon],
  template: `
    @if (count() > 1) {
      <nav aria-label="Pages">
        <button
          type="button"
          class="icon-btn"
          aria-label="Previous page"
          [disabled]="page() === 1"
          (click)="page.set(page() - 1)"
        >
          <app-icon name="chevron-left" />
        </button>
        @for (n of numbers(); track n) {
          <button
            type="button"
            class="icon-btn"
            [class.current]="n === page()"
            [attr.aria-current]="n === page() ? 'page' : null"
            [attr.aria-label]="'Page ' + n"
            (click)="page.set(n)"
          >
            {{ n }}
          </button>
        }
        <button
          type="button"
          class="icon-btn"
          aria-label="Next page"
          [disabled]="page() === count()"
          (click)="page.set(page() + 1)"
        >
          <app-icon name="chevron-right" />
        </button>
      </nav>
    }
  `,
  styles: `
    nav {
      display: flex;
      justify-content: center;
      gap: 0.25rem;
      margin-top: 2.5rem;
      font-weight: 600;
    }
    .icon-btn {
      border-radius: 50%;
    }
    .current,
    .current:hover {
      background: var(--lime);
    }
    button:disabled {
      opacity: 0.35;
      cursor: default;
    }
  `,
})
export class Pagination {
  readonly total = input.required<number>();
  readonly pageSize = input(9);
  readonly page = model(1);
  protected readonly count = computed(() => Math.ceil(this.total() / this.pageSize()));
  protected readonly numbers = computed(() =>
    Array.from({ length: this.count() }, (_, i) => i + 1),
  );
}
