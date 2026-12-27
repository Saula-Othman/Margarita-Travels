package tn.esprit.mrgarita.loyaltypromotions.messaging;

import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tn.esprit.mrgarita.loyaltypromotions.config.RabbitConfig;
import tn.esprit.mrgarita.loyaltypromotions.dto.BookingCancelledData;
import tn.esprit.mrgarita.loyaltypromotions.dto.EventEnvelope;
import tn.esprit.mrgarita.loyaltypromotions.service.LoyaltyService;

/**
 * Takes back the points after booking.cancelled (published by Booking) or
 * payment.refunded (published by Payment). A cancellation can send both: only
 * the first one removes points.
 */
@Component
@RequiredArgsConstructor
public class BookingCancelledListener {

    private final LoyaltyService loyaltyService;

    @RabbitListener(queues = RabbitConfig.BOOKING_CANCELLED_QUEUE)
    public void onBookingCancelled(EventEnvelope<BookingCancelledData> event) {
        loyaltyService.handleBookingCancelled(event);
    }
}
