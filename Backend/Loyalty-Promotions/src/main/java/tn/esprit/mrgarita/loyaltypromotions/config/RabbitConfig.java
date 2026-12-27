package tn.esprit.mrgarita.loyaltypromotions.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RabbitMQ convention of the team: one topic exchange "margarita.events",
 * routing key = event name, one queue per listener.
 */
@Configuration
public class RabbitConfig {

    public static final String EXCHANGE = "margarita.events";
    public static final String PAYMENT_DONE = "payment.done";
    public static final String BOOKING_CANCELLED = "booking.cancelled";
    public static final String PAYMENT_REFUNDED = "payment.refunded";
    public static final String POINTS_ADDED = "points.added";
    public static final String PAYMENT_DONE_QUEUE = "loyalty.payment-done";
    public static final String BOOKING_CANCELLED_QUEUE = "loyalty.booking-cancelled";

    @Bean
    public TopicExchange eventsExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    @Bean
    public Queue paymentDoneQueue() {
        return QueueBuilder.durable(PAYMENT_DONE_QUEUE).build();
    }

    @Bean
    public Binding paymentDoneBinding(Queue paymentDoneQueue, TopicExchange eventsExchange) {
        return BindingBuilder.bind(paymentDoneQueue).to(eventsExchange).with(PAYMENT_DONE);
    }

    @Bean
    public Queue bookingCancelledQueue() {
        return QueueBuilder.durable(BOOKING_CANCELLED_QUEUE).build();
    }

    @Bean
    public Binding bookingCancelledBinding(Queue bookingCancelledQueue, TopicExchange eventsExchange) {
        return BindingBuilder.bind(bookingCancelledQueue).to(eventsExchange).with(BOOKING_CANCELLED);
    }

    /** Refund made by an agent in Payment: same queue, because the data and the work are the same. */
    @Bean
    public Binding paymentRefundedBinding(Queue bookingCancelledQueue, TopicExchange eventsExchange) {
        return BindingBuilder.bind(bookingCancelledQueue).to(eventsExchange).with(PAYMENT_REFUNDED);
    }

    /** Messages are sent and read as JSON. Used by RabbitTemplate and the listeners. */
    @Bean
    public MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }
}
