package tn.esprit.mrgarita.reviews.messaging;

/**
 * "offer.updated" sent by Cataloge (flat JSON, not an envelope). Only the fields Reviews needs.
 *
 * @param action CREATED, UPDATED, DELETED or SEATS_CHANGED
 */
public record OfferUpdatedEvent(String eventId, String action, Long offerId) {
}
