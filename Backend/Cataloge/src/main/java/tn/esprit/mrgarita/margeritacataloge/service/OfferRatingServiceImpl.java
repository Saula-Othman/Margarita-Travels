package tn.esprit.mrgarita.margeritacataloge.service;

import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.mrgarita.margeritacataloge.client.ReviewsClient;
import tn.esprit.mrgarita.margeritacataloge.entity.CompletedTrip;
import tn.esprit.mrgarita.margeritacataloge.repository.CompletedTripRepository;
import tn.esprit.mrgarita.margeritacataloge.repository.OfferRepository;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class OfferRatingServiceImpl implements OfferRatingService {

    private final ReviewsClient reviewsClient;
    private final OfferRepository offerRepository;
    private final CompletedTripRepository completedTripRepository;

    // No transaction here: the database must not wait for an HTTP call
    @Override
    public void refreshRating(Long offerId) {
        ReviewsClient.ReviewStats stats = reviewsClient.getStats(offerId);
        offerRepository.saveRating(offerId, stats.count() == 0 ? null : stats.average(), stats.count());
    }

    @Override
    public void refreshRatingIfPossible(Long offerId) {
        try {
            refreshRating(offerId);
        } catch (FeignException ex) {
            log.warn("Reviews does not answer, offer {} keeps its last rating: {}", offerId, ex.getMessage());
        }
    }

    @Override
    @Transactional
    public void addCompletedTrip(String bookingId, List<Long> offerIds) {
        for (Long offerId : offerIds) {
            if (!completedTripRepository.existsByBookingIdAndOfferId(bookingId, offerId)
                    && offerRepository.addBooking(offerId) == 1) {
                completedTripRepository.save(new CompletedTrip(bookingId, offerId));
            }
        }
    }
}
