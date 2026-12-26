package tn.esprit.mrgarita.reviews.service;

import tn.esprit.mrgarita.reviews.dto.PageResponse;
import tn.esprit.mrgarita.reviews.dto.ReviewResponse;
import tn.esprit.mrgarita.reviews.dto.ReviewStatsResponse;
import tn.esprit.mrgarita.reviews.entity.ReviewStatus;

/**
 * Reading reviews. Not read-only: a new translation is saved the first time it is asked for.
 */
public interface ReviewQueryService {

    ReviewResponse findById(Long id, String lang);

    /**
     * @param sort   recent (default), best or worst
     * @param rating only this number of stars, when given
     */
    PageResponse<ReviewResponse> findByOffer(Long offerId, int page, int size, String sort, Integer rating,
                                                    String lang);

    /** Moderation page: every review, or only one status (REPORTED to see what to check). */
    PageResponse<ReviewResponse> findAll(ReviewStatus status, int page, int size);

    ReviewStatsResponse stats(Long offerId);
}
