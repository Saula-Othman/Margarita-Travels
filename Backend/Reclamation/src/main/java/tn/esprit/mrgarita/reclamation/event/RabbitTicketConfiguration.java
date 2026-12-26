package tn.esprit.mrgarita.reclamation.event;

import org.springframework.amqp.core.TopicExchange;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "reclamation.events.enabled", havingValue = "true")
class RabbitTicketConfiguration {
    static final String EXCHANGE = "margarita.events";

    @Bean
    TopicExchange margaritaEventsExchange() {
        return new TopicExchange(EXCHANGE);
    }
}
