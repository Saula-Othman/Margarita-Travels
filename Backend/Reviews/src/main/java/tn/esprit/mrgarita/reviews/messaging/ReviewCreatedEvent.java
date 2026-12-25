package tn.esprit.mrgarita.reviews.messaging;

import java.util.Map;

/**
 * Spring event raised inside the service when a review is saved. After the commit it is sent to
 * RabbitMQ as "review.created" and it starts the Gemini agent.
 *
 * @param criteria criterion name -> score
 */
public record ReviewCreatedEvent(Long reviewId, Long offerId, String userId, int rating, String comment,
                                 String language, Map<String, Integer> criteria) {
}
