package tn.esprit.mrgarita.booking.messaging;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tn.esprit.mrgarita.booking.config.RabbitMQConfig;
import tn.esprit.mrgarita.booking.entity.BookingStatus;
import tn.esprit.mrgarita.booking.event.PaymentResultEvent;
import tn.esprit.mrgarita.booking.service.BookingService;

@Component
public class PaymentResultListener {

    private final BookingService bookingService;

    public PaymentResultListener(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @RabbitListener(queues = RabbitMQConfig.PAYMENT_RESULT_QUEUE)
    public void onPaymentResult(PaymentResultEvent event) {
        BookingStatus status = event.success() ? BookingStatus.CONFIRMED : BookingStatus.CANCELLED;
        bookingService.updateStatus(event.bookingId(), status);
    }
}
