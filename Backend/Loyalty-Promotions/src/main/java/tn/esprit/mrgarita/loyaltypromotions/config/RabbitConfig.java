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
    public static final String POINTS_ADDED = "points.added";
    public static final String PAYMENT_DONE_QUEUE = "loyalty.payment-done";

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

    /** Messages are sent and read as JSON. Used by RabbitTemplate and the listeners. */
    @Bean
    public MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }
}
