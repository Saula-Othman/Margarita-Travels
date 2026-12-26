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
        if (event.type() == null || event.data() == null || event.data().bookingId() == null) {
            log.error("Payment event ignored, it is not valid: {}", event);
            return;
        }
        String bookingId = event.data().bookingId();
        try {
            switch (event.type()) {
                case RabbitMQConfig.PAYMENT_DONE -> bookingService.updateStatus(bookingId, BookingStatus.CONFIRMED);
                case RabbitMQConfig.PAYMENT_FAILED -> bookingService.cancelAfterFailedPayment(bookingId);
                case RabbitMQConfig.PAYMENT_REFUNDED -> bookingService.updateStatus(bookingId, BookingStatus.REFUNDED);
                default -> {
                    log.error("Payment event ignored, unknown type: {}", event);
                    return;
                }
            }
            log.info("Booking {} updated after {}", bookingId, event.type());
        } catch (InvalidBookingStatusException | ResourceNotFoundException ex) {
            // Rethrowing would make RabbitMQ deliver the same message again forever
            log.error("Payment event ignored: {}", ex.getMessage());
        }
    }
}
