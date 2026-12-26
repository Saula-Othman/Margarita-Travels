package tn.esprit.mrgarita.reviews.service;

import tn.esprit.mrgarita.reviews.messaging.EventEnvelope;

/** Records who travelled on which offer, from booking.completed. */
public interface EligibilityService {

    /**
     * Reads data = {bookingId, userId, offerId} as in the contract, or offerIds = [..] when the booking
     * has several items. A message received twice is saved once.
     *
     * @return the number of new rows
     * @throws IllegalArgumentException when a field is missing
     */
    int register(EventEnvelope event);
}
