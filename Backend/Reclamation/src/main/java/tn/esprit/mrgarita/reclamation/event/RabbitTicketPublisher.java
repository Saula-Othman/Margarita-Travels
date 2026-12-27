package tn.esprit.mrgarita.reclamation.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import tools.jackson.databind.json.JsonMapper;

@Component
@ConditionalOnProperty(name = "reclamation.events.enabled", havingValue = "true")
public class RabbitTicketPublisher {
    private static final Logger LOG = LoggerFactory.getLogger(RabbitTicketPublisher.class);
    private final RabbitTemplate rabbit;
    private final JsonMapper json;

    public RabbitTicketPublisher(RabbitTemplate rabbit, JsonMapper json) {
        this.rabbit = rabbit;
        this.json = json;
    }

    @TransactionalEventListener
    public void publier(TicketEvent event) {
        try {
            var properties = new MessageProperties();
            properties.setContentType(MessageProperties.CONTENT_TYPE_JSON);
            properties.setMessageId(event.eventId().toString());
            rabbit.send(RabbitTicketConfiguration.EXCHANGE, event.type(),
                    new Message(json.writeValueAsBytes(event), properties));
        } catch (RuntimeException exception) {
            LOG.error("Publication RabbitMQ échouée pour l'événement {}", event.eventId(), exception);
        }
    }
}
