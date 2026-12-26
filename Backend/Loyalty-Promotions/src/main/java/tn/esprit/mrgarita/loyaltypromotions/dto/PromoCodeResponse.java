package tn.esprit.mrgarita.loyaltypromotions.dto;

import java.time.Instant;
import tn.esprit.mrgarita.loyaltypromotions.entity.PromoCode;

public record PromoCodeResponse(String code, int discountPct, Instant expiresAt, boolean active) {

    public static PromoCodeResponse from(PromoCode promo) {
        return new PromoCodeResponse(promo.getCode(), promo.getDiscountPct(), promo.getExpiresAt(), promo.isActive());
    }
}
