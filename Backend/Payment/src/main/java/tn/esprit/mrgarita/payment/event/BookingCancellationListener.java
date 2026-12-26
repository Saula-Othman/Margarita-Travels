package tn.esprit.mrgarita.payment.event;

import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.stereotype.Component;
import tn.esprit.mrgarita.payment.config.RabbitConfig;
import tn.esprit.mrgarita.payment.finance.Checkout;
import tools.jackson.databind.ObjectMapper;

@Component
@RequiredArgsConstructor
public class BookingCancellationListener {
    private final Checkout checkout;
    private final ObjectMapper mapper;

    @RabbitListener(queues = RabbitConfig.CANCELLATIONS)
    public void receive(Message message) {
        EventEnvelope envelope;
        UUID booking;
        String owner;
        int percent;
        try {
            envelope = mapper.readValue(message.getBody(), EventEnvelope.class);
            if (!RabbitConfig.BOOKING_CANCELLED.equals(envelope.type()) || envelope.data() == null
                    || !(envelope.data().get("userId") instanceof String user) || user.isBlank()
                    || !(envelope.data().get("bookingId") instanceof String id)
                    || !(envelope.data().get("refundPercent") instanceof Integer rate)
                    || rate < 0 || rate > 100) {
                throw new IllegalArgumentException("Invalid cancellation");
            }
            booking = UUID.fromString(id);
            if (!booking.toString().equalsIgnoreCase(id)) throw new IllegalArgumentException("Invalid UUID");
            owner = user;
            percent = rate;
        } catch (RuntimeException ex) {
            throw new AmqpRejectAndDontRequeueException("Invalid booking.cancelled payload", ex);
        }
        checkout.onCancellation(booking, owner, percent);
    }
}
