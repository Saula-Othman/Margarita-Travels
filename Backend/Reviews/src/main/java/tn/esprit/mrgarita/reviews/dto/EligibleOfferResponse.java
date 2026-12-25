package tn.esprit.mrgarita.reviews.dto;

import java.time.Instant;

public record EligibleOfferResponse(Long offerId, String bookingId, Instant completedAt) {
}
