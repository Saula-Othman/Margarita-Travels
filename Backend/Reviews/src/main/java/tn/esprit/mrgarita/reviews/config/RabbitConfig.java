package tn.esprit.mrgarita.reviews.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** One topic exchange for all services (see Documentation/API-Contracts.md, section 4). */
@Configuration
public class RabbitConfig {

    public static final String EXCHANGE = "margarita.events";
    public static final String BOOKING_COMPLETED = "booking.completed";
    public static final String OFFER_UPDATED = "offer.updated";
    public static final String REVIEW_CREATED = "review.created";

    public static final String BOOKING_COMPLETED_QUEUE = "reviews.booking-completed";
    public static final String OFFER_UPDATED_QUEUE = "reviews.offer-updated";

    @Bean
    public TopicExchange eventsExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    @Bean
    public Queue bookingCompletedQueue() {
        return new Queue(BOOKING_COMPLETED_QUEUE, true);
    }

    @Bean
    public Queue offerUpdatedQueue() {
        return new Queue(OFFER_UPDATED_QUEUE, true);
    }

    @Bean
    public Binding bookingCompletedBinding() {
        return BindingBuilder.bind(bookingCompletedQueue()).to(eventsExchange()).with(BOOKING_COMPLETED);
    }

    @Bean
    public Binding offerUpdatedBinding() {
        return BindingBuilder.bind(offerUpdatedQueue()).to(eventsExchange()).with(OFFER_UPDATED);
    }

    /** JSON messages, so any service can read them. */
    @Bean
    public MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }
}
