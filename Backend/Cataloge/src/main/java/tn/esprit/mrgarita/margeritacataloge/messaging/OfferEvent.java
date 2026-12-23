package tn.esprit.mrgarita.margeritacataloge.messaging;

import tn.esprit.mrgarita.margeritacataloge.entity.OfferType;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Body of the "offer.updated" event. Consumers must not depend on Cataloge classes:
 * they read this JSON only.
 *
 * @param action CREATED, UPDATED, DELETED or SEATS_CHANGED
 */
public record OfferEvent(
        String eventId,
        String action,
        Long offerId,
        String title,
        OfferType type,
        BigDecimal price,
        int availableSeats,
        Long destinationId,
        String userId,
        Instant occurredAt) {
}
