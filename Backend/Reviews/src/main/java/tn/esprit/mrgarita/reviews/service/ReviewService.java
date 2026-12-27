package tn.esprit.mrgarita.reviews.service;

import tn.esprit.mrgarita.reviews.config.CurrentUser;
import tn.esprit.mrgarita.reviews.dto.EligibleOfferResponse;
import tn.esprit.mrgarita.reviews.dto.ReviewRequest;
import tn.esprit.mrgarita.reviews.dto.ReviewResponse;
import tn.esprit.mrgarita.reviews.entity.Review;

import java.util.List;

/** Writing reviews: add, edit, delete, plus "my reviews" and "what can I review". */
public interface ReviewService {

    ReviewResponse create(CurrentUser user, ReviewRequest request);

    ReviewResponse update(CurrentUser user, Long id, ReviewRequest request);

    /** The author, an agent or an admin can delete. Reports, reply, scores and translations go with it. */
    void delete(CurrentUser user, Long id);

    List<ReviewResponse> findMine(CurrentUser user, String lang);

    /** Offers I travelled on and did not review yet. */
    List<EligibleOfferResponse> findEligible(CurrentUser user);

    /** Called when Cataloge deletes an offer. */
    int hideReviewsOfOffer(Long offerId);

    Review get(Long id);
}
