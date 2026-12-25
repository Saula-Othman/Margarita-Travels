package tn.esprit.mrgarita.reviews.messaging;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tn.esprit.mrgarita.reviews.config.RabbitConfig;
import tn.esprit.mrgarita.reviews.service.EligibilityService;

/** booking.completed from Booking: the client may now review the offers of this booking. */
@Slf4j
@Component
@RequiredArgsConstructor
public class BookingCompletedListener {

    private final EligibilityService eligibilityService;

    @RabbitListener(queues = RabbitConfig.BOOKING_COMPLETED_QUEUE)
    public void onBookingCompleted(EventEnvelope event) {
        try {
            int added = eligibilityService.register(event);
            log.info("booking.completed {}: {} offer(s) can now be reviewed", event.eventId(), added);
        } catch (IllegalArgumentException ex) {
            // Rethrowing would make RabbitMQ deliver the same message again forever
            log.error("booking.completed ignored, it is not valid: {} ({})", ex.getMessage(), event);
        }
    }
}
