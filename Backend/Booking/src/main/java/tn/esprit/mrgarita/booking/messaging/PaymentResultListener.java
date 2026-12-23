package tn.esprit.mrgarita.booking.messaging;

import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tn.esprit.mrgarita.booking.config.RabbitMQConfig;
import tn.esprit.mrgarita.booking.entity.BookingStatus;
import tn.esprit.mrgarita.booking.event.PaymentResultEvent;
import tn.esprit.mrgarita.booking.service.BookingService;
import tn.esprit.mrgarita.booking.service.InvalidBookingStatusException;
import tn.esprit.mrgarita.booking.service.ResourceNotFoundException;

@Slf4j
@Component
public class PaymentResultListener {

    private final BookingService bookingService;

    public PaymentResultListener(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @RabbitListener(queues = RabbitMQConfig.PAYMENT_RESULT_QUEUE)
    public void onPaymentResult(PaymentResultEvent event) {
        BookingStatus status = statusFor(event.type());
        if (status == null || event.data() == null || event.data().bookingId() == null) {
            log.error("Payment event ignored, it is not valid: {}", event);
            return;
        }
        try {
            bookingService.updateStatus(event.data().bookingId(), status);
            log.info("Booking {} is {} after {}", event.data().bookingId(), status, event.type());
        } catch (InvalidBookingStatusException | ResourceNotFoundException ex) {
            // Rethrowing would make RabbitMQ deliver the same message again forever
            log.error("Payment event ignored: {}", ex.getMessage());
        }
    }

    private BookingStatus statusFor(String type) {
        if (RabbitMQConfig.PAYMENT_DONE.equals(type)) {
            return BookingStatus.CONFIRMED;
        }
        return RabbitMQConfig.PAYMENT_FAILED.equals(type) ? BookingStatus.CANCELLED : null;
    }
}
