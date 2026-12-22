package tn.esprit.mrgarita.margeritacataloge.messaging;

import tn.esprit.mrgarita.margeritacataloge.config.RabbitConfig;
import tn.esprit.mrgarita.margeritacataloge.dto.OfferResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Instant;
import java.util.UUID;

/**
 * Publishes "offer.updated". The message is sent only after the database transaction commits,
 * and a broker failure never breaks the business operation (it is logged).
 */
@Slf4j
@Component
public class OfferEventPublisher {

    public static final String CREATED = "CREATED";
    public static final String UPDATED = "UPDATED";
    public static final String DELETED = "DELETED";
    public static final String SEATS_CHANGED = "SEATS_CHANGED";

    private final RabbitTemplate rabbitTemplate;
    private final boolean enabled;

    public OfferEventPublisher(RabbitTemplate rabbitTemplate,
                               @Value("${cataloge.events.enabled:true}") boolean enabled) {
        this.rabbitTemplate = rabbitTemplate;
        this.enabled = enabled;
    }

    public void publish(String action, OfferResponse offer) {
        if (!enabled) {
            return;
        }
        OfferEvent event = new OfferEvent(UUID.randomUUID().toString(), action, offer.id(), offer.title(),
                offer.type(), offer.price(), offer.availableSeats(), offer.destination().id(), offer.userId(),
                Instant.now());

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

    private void send(OfferEvent event) {
        try {
            rabbitTemplate.convertAndSend(RabbitConfig.EXCHANGE, RabbitConfig.OFFER_UPDATED, event);
            log.info("Published {} for offer {}", event.action(), event.offerId());
        } catch (AmqpException ex) {
            log.warn("Could not publish {} for offer {}: {}", event.action(), event.offerId(), ex.getMessage());
        }
    }
}
