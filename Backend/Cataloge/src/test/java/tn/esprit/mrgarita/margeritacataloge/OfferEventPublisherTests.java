package tn.esprit.mrgarita.margeritacataloge;

import tn.esprit.mrgarita.margeritacataloge.config.RabbitConfig;
import tn.esprit.mrgarita.margeritacataloge.dto.DestinationResponse;
import tn.esprit.mrgarita.margeritacataloge.dto.OfferResponse;
import tn.esprit.mrgarita.margeritacataloge.entity.OfferType;
import tn.esprit.mrgarita.margeritacataloge.messaging.OfferEvent;
import tn.esprit.mrgarita.margeritacataloge.messaging.OfferEventPublisher;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.AmqpConnectException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.math.BigDecimal;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class OfferEventPublisherTests {

    private final RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);

    private OfferResponse offer() {
        return new OfferResponse(7L, "Paris weekend", OfferType.HOTEL, new BigDecimal("350.00"), 4, "agent-1",
                Instant.now(), new DestinationResponse(3L, "France", "Paris", "agent-1"), null, 0, 0);
    }

    @Test
    void publishesEventOnTheSharedExchange() {
        new OfferEventPublisher(rabbitTemplate, true).publish(OfferEventPublisher.CREATED, offer());

        ArgumentCaptor<OfferEvent> captor = ArgumentCaptor.forClass(OfferEvent.class);
        verify(rabbitTemplate).convertAndSend(eq(RabbitConfig.EXCHANGE), eq(RabbitConfig.OFFER_UPDATED),
                captor.capture());
        assertEquals("CREATED", captor.getValue().action());
        assertEquals(7L, captor.getValue().offerId());
        assertEquals(3L, captor.getValue().destinationId());
        assertNotNull(captor.getValue().eventId());
    }

    @Test
    void doesNothingWhenDisabled() {
        new OfferEventPublisher(rabbitTemplate, false).publish(OfferEventPublisher.UPDATED, offer());
        verifyNoInteractions(rabbitTemplate);
    }

    @Test
    void brokerFailureDoesNotBreakTheCaller() {
        doThrow(new AmqpConnectException(new RuntimeException("down")))
                .when(rabbitTemplate).convertAndSend(anyString(), anyString(), any(Object.class));
        assertDoesNotThrow(() -> new OfferEventPublisher(rabbitTemplate, true)
                .publish(OfferEventPublisher.DELETED, offer()));
    }
}
