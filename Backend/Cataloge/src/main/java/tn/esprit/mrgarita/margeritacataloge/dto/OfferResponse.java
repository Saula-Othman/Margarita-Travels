package tn.esprit.mrgarita.margeritacataloge.dto;

import tn.esprit.mrgarita.margeritacataloge.entity.OfferType;

import java.math.BigDecimal;
import java.time.Instant;

public record OfferResponse(
        Long id,
        String title,
        OfferType type,
        BigDecimal price,
        int availableSeats,
        String userId,
        Instant createdAt,
        DestinationResponse destination,
        Double averageRating,
        int reviewCount,
        int bookingCount) {
}
