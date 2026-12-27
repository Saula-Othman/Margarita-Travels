package tn.esprit.mrgarita.margeritacataloge.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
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
    public static final String REVIEW_CREATED = "review.created";
    public static final String BOOKING_COMPLETED = "booking.completed";

    /** Queues of Cataloge. Reviews has its own queue for booking.completed: both get a copy. */
    public static final String REVIEW_CREATED_QUEUE = "cataloge.review-created";
    public static final String BOOKING_COMPLETED_QUEUE = "cataloge.booking-completed";

    @Bean
    public TopicExchange margaritaEventsExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    @Bean
    public Queue reviewCreatedQueue() {
        return new Queue(REVIEW_CREATED_QUEUE, true);
    }

    @Bean
    public Queue bookingCompletedQueue() {
        return new Queue(BOOKING_COMPLETED_QUEUE, true);
    }

    @Bean
    public Binding reviewCreatedBinding() {
        return BindingBuilder.bind(reviewCreatedQueue()).to(margaritaEventsExchange()).with(REVIEW_CREATED);
    }

    @Bean
    public Binding bookingCompletedBinding() {
        return BindingBuilder.bind(bookingCompletedQueue()).to(margaritaEventsExchange()).with(BOOKING_COMPLETED);
    }

    /** Messages are sent as JSON, so any service (not only Java ones) can read them. */
    @Bean
    public MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }
}
