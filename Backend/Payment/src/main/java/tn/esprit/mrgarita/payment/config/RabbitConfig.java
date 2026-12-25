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

    public static final String PAYMENT_REFUNDED = "payment.refunded";
    public static final String BOOKING_CANCELLED = "booking.cancelled";
    public static final String CANCELLATIONS = "payment.booking.cancelled";

    @Bean
    org.springframework.amqp.core.Queue cancellations() {
        return new org.springframework.amqp.core.Queue(CANCELLATIONS, true);
    }

    @Bean
    org.springframework.amqp.core.Binding bookingCancellations(org.springframework.amqp.core.Queue cancellations,
                                                               TopicExchange eventsExchange) {
        return org.springframework.amqp.core.BindingBuilder.bind(cancellations).to(eventsExchange).with(BOOKING_CANCELLED);
    }

    @Bean
    TopicExchange eventsExchange() {
        return new TopicExchange(EXCHANGE);
    }

    @Bean
    MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }
}
