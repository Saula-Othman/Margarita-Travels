package tn.esprit.mrgarita.reviews.messaging;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tn.esprit.mrgarita.reviews.config.RabbitConfig;
import tn.esprit.mrgarita.reviews.service.ReviewService;

/** offer.updated from Cataloge: when an offer is deleted, its reviews are hidden. */
@Slf4j
@Component
@RequiredArgsConstructor
public class OfferUpdatedListener {

    private final ReviewService reviewService;

    @RabbitListener(queues = RabbitConfig.OFFER_UPDATED_QUEUE)
    public void onOfferUpdated(OfferUpdatedEvent event) {
        if (event == null || event.offerId() == null || !"DELETED".equals(event.action())) {
            return;
        }
        int hidden = reviewService.hideReviewsOfOffer(event.offerId());
        log.info("Offer {} was deleted: {} review(s) hidden", event.offerId(), hidden);
    }
}
