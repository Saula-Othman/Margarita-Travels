package tn.esprit.mrgarita.margeritacataloge.messaging;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tn.esprit.mrgarita.margeritacataloge.config.RabbitConfig;
import tn.esprit.mrgarita.margeritacataloge.service.OfferRatingService;

import java.util.List;

/** Messages from Reviews and Booking that change the rating or the success of an offer. */
@Slf4j
@Component
@RequiredArgsConstructor
public class OfferRatingListener {

    private final OfferRatingService offerRatingService;

    /** Reads the average again in Reviews, so a message received twice changes nothing. */
    @RabbitListener(queues = RabbitConfig.REVIEW_CREATED_QUEUE)
    public void onReviewCreated(ReviewCreatedEvent event) {
        if (event.data() == null || event.data().offerId() == null) {
            log.warn("review.created ignored, it is not valid: {}", event);
            return;
        }
        offerRatingService.refreshRating(event.data().offerId());
    }

    @RabbitListener(queues = RabbitConfig.BOOKING_COMPLETED_QUEUE)
    public void onBookingCompleted(BookingCompletedEvent event) {
        if (event.data() == null || event.data().bookingId() == null || event.data().offerIds() == null) {
            log.warn("booking.completed ignored, it is not valid: {}", event);
            return;
        }
        offerRatingService.addCompletedTrip(event.data().bookingId(), event.data().offerIds());
    }

    // Only the fields that Cataloge needs. JSON turns the text IDs of Booking ("12") into numbers.
    public record ReviewCreatedEvent(String eventId, Data data) {
        public record Data(Long offerId) {
        }
    }

    public record BookingCompletedEvent(String eventId, Data data) {
        public record Data(String bookingId, List<Long> offerIds) {
        }
    }
}
