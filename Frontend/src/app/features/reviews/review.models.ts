export interface Review {
  id: number;
  userId: string;
  offerId: number;
  rating: number;
  comment: string;
}

export type ReviewRequest = Pick<Review, 'offerId' | 'rating' | 'comment'>;
