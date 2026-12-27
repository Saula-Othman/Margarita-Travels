package tn.esprit.mrgarita.margeritacataloge.service;

import java.util.List;

/** Rating and success of an offer. The data comes from Reviews and Booking. */
public interface OfferRatingService {

    /** Reads the rating in Reviews (REST) and saves it. Fails if Reviews does not answer. */
    void refreshRating(Long offerId);

    /** Same, but if Reviews does not answer, the last saved rating stays. */
    void refreshRatingIfPossible(Long offerId);

    /** Counts a finished trip once for each offer, even if the message arrives twice. */
    void addCompletedTrip(String bookingId, List<Long> offerIds);
}
