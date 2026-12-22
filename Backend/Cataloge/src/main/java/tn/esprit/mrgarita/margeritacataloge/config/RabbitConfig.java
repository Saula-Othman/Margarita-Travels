package tn.esprit.mrgarita.margeritacataloge.config;

import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    /** One topic exchange shared by all services (see Documentation/API-Contracts.md). */
    public static final String EXCHANGE = "margarita.events";
    public static final String OFFER_UPDATED = "offer.updated";

    @Bean
    public TopicExchange margaritaEventsExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    /** Messages are sent as JSON, so any service (not only Java ones) can read them. */
    @Bean
    public MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }
}
