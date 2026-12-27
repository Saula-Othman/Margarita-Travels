package tn.esprit.mrgarita.reviews.messaging;

/**
 * Spring event raised inside the service when a review is saved. After the commit it is sent to
 * RabbitMQ as "review.created".
 */
public record ReviewCreatedEvent(Long reviewId, Long offerId, String userId, int rating) {
}
