package tn.esprit.mrgarita.payment.config;

import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    /** One topic exchange for the whole platform (API contract, section 4). */
    public static final String EXCHANGE = "margarita.events";
    public static final String PAYMENT_DONE = "payment.done";
    public static final String PAYMENT_FAILED = "payment.failed";

    @Bean
    TopicExchange eventsExchange() {
        return new TopicExchange(EXCHANGE);
    }

    @Bean
    MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }
}
