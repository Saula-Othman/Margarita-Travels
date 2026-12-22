import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { UserNamePipe } from '../../../shared/pipes/user-name.pipe';
import { Confirm } from '../../../shared/ui/confirm';
import { Icon } from '../../../shared/ui/icon';
import { Stars } from '../../../shared/ui/stars';
import { ToastService } from '../../../shared/ui/toast';
import { Review } from '../review.models';
import { ReviewService } from '../review.service';

@Component({
  selector: 'app-review-admin',
  imports: [RouterLink, Confirm, Icon, Stars, UserNamePipe],
  template: `
    <div class="page-head">
      <div>
        <h1>Reviews</h1>
        <p>Delete a review only if it is insulting or not about the trip.</p>
      </div>
    </div>

    <div class="panel panel-flush table-wrap">
      <table class="table">
        <thead>
          <tr>
            <th>Rating</th>
            <th>Comment</th>
            <th>Client</th>
            <th>Offer</th>
            <th><span class="sr-only">Actions</span></th>
          </tr>
        </thead>
        <tbody>
          @for (r of reviews(); track r.id) {
            <tr>
              <td><app-stars [value]="r.rating" [size]="16" /></td>
              <td class="wrap">{{ r.comment }}</td>
              <td>{{ r.userId | userName }}</td>
              <td>
                <a [routerLink]="['/offers', r.offerId]">Offer {{ r.offerId }}</a>
              </td>
              <td class="actions">
                <button
                  type="button"
                  class="icon-btn danger"
                  aria-label="Delete this review"
                  (click)="toDelete.set(r)"
                >
                  <app-icon name="trash-2" />
                </button>
              </td>
            </tr>
          } @empty {
            <tr>
              <td colspan="5" class="muted">No review yet.</td>
            </tr>
          }
        </tbody>
      </table>
    </div>

    <app-confirm
      heading="Delete this review?"
      [text]="'“' + toDelete()?.comment + '” You cannot undo this.'"
      action="Delete the review"
      [open]="!!toDelete()"
      (confirmed)="remove()"
      (cancelled)="toDelete.set(null)"
    />
  `,
})
export class ReviewAdmin {
  private readonly service = inject(ReviewService);
  private readonly toast = inject(ToastService);

  protected readonly reviews = signal<Review[]>([]);
  protected readonly toDelete = signal<Review | null>(null);

  constructor() {
    this.load();
  }

  private load(): void {
    this.service.list().subscribe((reviews) => this.reviews.set(reviews));
  }

  protected remove(): void {
    this.service.delete(this.toDelete()!.id).subscribe({
      next: () => {
        this.toast.success('Review deleted');
        this.load();
      },
      error: (e) => this.toast.error(e),
    });
    this.toDelete.set(null);
  }
}
