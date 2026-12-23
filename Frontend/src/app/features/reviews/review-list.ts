import { DecimalPipe } from '@angular/common';
import { Component, computed, effect, inject, input, signal } from '@angular/core';
import { AuthService } from '../../core/auth/auth.service';
import { UserNamePipe } from '../../shared/pipes/user-name.pipe';
import { RatingInput, Stars } from '../../shared/ui/stars';
import { ToastService } from '../../shared/ui/toast';
import { BookingService } from '../booking/booking.service';
import { Review } from './review.models';
import { ReviewService } from './review.service';

@Component({
  selector: 'app-review-list',
  imports: [DecimalPipe, Stars, RatingInput, UserNamePipe],
  templateUrl: './review-list.html',
  styleUrl: './review-list.scss',
})
export class ReviewList {
  private readonly service = inject(ReviewService);
  private readonly bookingService = inject(BookingService);
  private readonly auth = inject(AuthService);
  private readonly toast = inject(ToastService);

  readonly offerId = input.required<number>();

  protected readonly reviews = signal<Review[]>([]);
  protected readonly average = computed(
    () => this.reviews().reduce((sum, r) => sum + r.rating, 0) / (this.reviews().length || 1),
  );
  /** Only a client with a completed trip can write, and only once. */
  private readonly traveled = signal(false);
  protected readonly canWrite = computed(
    () => this.traveled() && !this.reviews().some((r) => r.userId === this.auth.user()?.userId),
  );
  protected readonly rating = signal(0);
  protected readonly error = signal('');

  constructor() {
    effect(() => {
      const offerId = this.offerId();
      this.load(offerId);
      if (this.auth.user()?.role === 'CLIENT') {
        this.bookingService
          .mine()
          .subscribe((list) =>
            this.traveled.set(list.some((b) => b.offerId === offerId && b.status === 'COMPLETED')),
          );
      }
    });
  }

  private load(offerId: number): void {
    this.service.forOffer(offerId).subscribe((reviews) => this.reviews.set(reviews));
  }

  protected publish(event: Event, comment: string): void {
    event.preventDefault();
    if (!this.rating() || !comment.trim()) {
      this.error.set('Choose a rating and write a comment.');
      return;
    }
    this.error.set('');
    this.service
      .create({ offerId: this.offerId(), rating: this.rating(), comment: comment.trim() })
      .subscribe({
        next: () => {
          this.toast.success('Review published');
          this.load(this.offerId());
        },
        error: (e) => this.toast.error(e),
      });
  }
}
