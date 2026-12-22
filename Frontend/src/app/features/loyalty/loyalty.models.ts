export interface LoyaltyAccount {
  userId: string;
  points: number;
}

export interface PromoCode {
  code: string;
  discountPct: number;
  expiresAt: string;
  active: boolean;
}

export type PromoRequest = Pick<PromoCode, 'code' | 'discountPct' | 'expiresAt'>;
