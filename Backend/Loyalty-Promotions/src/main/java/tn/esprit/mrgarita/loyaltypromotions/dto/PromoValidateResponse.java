package tn.esprit.mrgarita.loyaltypromotions.dto;

import java.time.Instant;

/** Answer of POST /promos/validate when the code can be used. */
public record PromoValidateResponse(String code, boolean valid, boolean active, int discountPct, Instant expiresAt) {
}
