package tn.esprit.mrgarita.reviews.messaging;

import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import tn.esprit.mrgarita.reviews.config.RabbitConfig;

import java.util.Map;

/**
 * Sends "review.created" after the database commit. A broker failure never breaks the review
 * (it is only logged), like OfferEventPublisher in Cataloge.
 */
@Slf4j
@Component
public class ReviewEventPublisher {

    private final RabbitTemplate rabbitTemplate;
    private final boolean enabled;

    public ReviewEventPublisher(RabbitTemplate rabbitTemplate,
                                @Value("${reviews.events.enabled:true}") boolean enabled) {
        this.rabbitTemplate = rabbitTemplate;
        this.enabled = enabled;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onReviewCreated(ReviewCreatedEvent event) {
        if (!enabled) {
            return;
        }
        EventEnvelope envelope = EventEnvelope.of(RabbitConfig.REVIEW_CREATED, Map.of(
                "reviewId", event.reviewId(),
                "offerId", event.offerId(),
                "userId", event.userId(),
                "rating", event.rating()));
        try {
            rabbitTemplate.convertAndSend(RabbitConfig.EXCHANGE, RabbitConfig.REVIEW_CREATED, envelope);
            log.info("Published review.created for review {}", event.reviewId());
        } catch (AmqpException ex) {
            log.warn("Could not publish review.created for review {}: {}", event.reviewId(), ex.getMessage());
        }
    }
}
