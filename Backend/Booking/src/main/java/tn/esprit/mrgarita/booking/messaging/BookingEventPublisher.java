package tn.esprit.mrgarita.booking.messaging;

import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import tn.esprit.mrgarita.booking.config.RabbitMQConfig;
import tn.esprit.mrgarita.booking.entity.Booking;
import tn.esprit.mrgarita.booking.entity.BookingItem;
import tn.esprit.mrgarita.booking.event.EventEnvelope;

import java.util.Map;

/**
 * The event is sent only after the database commit, and a RabbitMQ failure
 * never blocks the booking (it is logged).
 */
@Slf4j
@Component
public class BookingEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    public BookingEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    /** @param refundPercent part of the amount really paid that Payment must give back */
    public void publishCancelled(Booking booking, int refundPercent) {
        sendAfterCommit(EventEnvelope.of(RabbitMQConfig.BOOKING_CANCELLED, Map.of(
                "bookingId", booking.getId(),
                "userId", booking.getUserId(),
                "refundPercent", refundPercent)));
    }

    /** The trip is finished: Reviews lets the client review each offer of the booking. */
    public void publishCompleted(Booking booking) {
        sendAfterCommit(EventEnvelope.of(RabbitMQConfig.BOOKING_COMPLETED, Map.of(
                "bookingId", booking.getId(),
                "userId", booking.getUserId(),
                "offerIds", booking.getItems().stream().map(BookingItem::getOfferId).distinct().toList())));
    }

    private void sendAfterCommit(EventEnvelope event) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    send(event);
                }
            });
        } else {
            send(event);
        }
    }

    private void send(EventEnvelope event) {
        try {
            rabbitTemplate.convertAndSend(RabbitMQConfig.EVENTS_EXCHANGE, event.type(), event, message -> {
                // Spring adds the name of our Java class, and a service without this class rejects the event
                message.getMessageProperties().getHeaders().remove("__TypeId__");
                return message;
            });
            log.info("Published {}: {}", event.type(), event.data());
        } catch (AmqpException ex) {
            log.error("Could not publish {} {}: {}", event.type(), event.data(), ex.getMessage());
        }
    }
}
