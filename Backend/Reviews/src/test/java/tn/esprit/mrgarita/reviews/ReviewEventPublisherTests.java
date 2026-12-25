package tn.esprit.mrgarita.reviews;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.AmqpConnectException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import tn.esprit.mrgarita.reviews.config.RabbitConfig;
import tn.esprit.mrgarita.reviews.messaging.EventEnvelope;
import tn.esprit.mrgarita.reviews.messaging.ReviewCreatedEvent;
import tn.esprit.mrgarita.reviews.messaging.ReviewEventPublisher;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class ReviewEventPublisherTests {

    private final RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);
    private final ReviewCreatedEvent event = new ReviewCreatedEvent(7L, 12L, "id-client", 5, "Top", "fr", Map.of());

    @Test
    void publishesReviewCreatedOnTheSharedExchange() {
        new ReviewEventPublisher(rabbitTemplate, true).onReviewCreated(event);

        ArgumentCaptor<EventEnvelope> captor = ArgumentCaptor.forClass(EventEnvelope.class);
        verify(rabbitTemplate).convertAndSend(eq(RabbitConfig.EXCHANGE), eq(RabbitConfig.REVIEW_CREATED),
                captor.capture());
        assertEquals("review.created", captor.getValue().type());
        assertEquals(7L, captor.getValue().data().get("reviewId"));
        assertEquals(5, captor.getValue().data().get("rating"));
        assertNotNull(captor.getValue().eventId());
    }

    @Test
    void doesNothingWhenDisabled() {
        new ReviewEventPublisher(rabbitTemplate, false).onReviewCreated(event);
        verifyNoInteractions(rabbitTemplate);
    }

    @Test
    void brokerFailureDoesNotBreakTheReview() {
        doThrow(new AmqpConnectException(new RuntimeException("down")))
                .when(rabbitTemplate).convertAndSend(anyString(), anyString(), any(Object.class));
        assertDoesNotThrow(() -> new ReviewEventPublisher(rabbitTemplate, true).onReviewCreated(event));
    }
}
