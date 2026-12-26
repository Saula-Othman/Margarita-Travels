package tn.esprit.mrgarita.booking.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    /** One topic exchange for all services (see Documentation/API-Contracts.md). */
    public static final String EVENTS_EXCHANGE = "margarita.events";
    public static final String PAYMENT_DONE = "payment.done";
    public static final String PAYMENT_FAILED = "payment.failed";
    public static final String PAYMENT_REFUNDED = "payment.refunded";
    public static final String BOOKING_CANCELLED = "booking.cancelled";
    public static final String BOOKING_COMPLETED = "booking.completed";
    public static final String PAYMENT_RESULT_QUEUE = "booking.payment-result";

    @Bean
    public TopicExchange eventsExchange() {
        return new TopicExchange(EVENTS_EXCHANGE, true, false);
    }

    @Bean
    public Queue paymentResultQueue() {
        return new Queue(PAYMENT_RESULT_QUEUE, true);
    }

    @Bean
    public Binding paymentDoneBinding() {
        return BindingBuilder.bind(paymentResultQueue()).to(eventsExchange()).with(PAYMENT_DONE);
    }

    @Bean
    public Binding paymentFailedBinding() {
        return BindingBuilder.bind(paymentResultQueue()).to(eventsExchange()).with(PAYMENT_FAILED);
    }

    @Bean
    public Binding paymentRefundedBinding() {
        return BindingBuilder.bind(paymentResultQueue()).to(eventsExchange()).with(PAYMENT_REFUNDED);
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }
}
