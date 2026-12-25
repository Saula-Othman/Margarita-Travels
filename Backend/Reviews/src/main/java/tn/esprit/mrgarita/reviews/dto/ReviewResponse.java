package tn.esprit.mrgarita.reviews.dto;

import tn.esprit.mrgarita.reviews.entity.ReviewStatus;

import java.time.Instant;
import java.util.List;

/**
 * @param language         language of the comment returned here
 * @param originalLanguage language the client wrote in
 * @param translated       true when comment and reply were translated for this answer
 */
public record ReviewResponse(
        Long id,
        String userId,
        Long offerId,
        int rating,
        String comment,
        String language,
        String originalLanguage,
        boolean translated,
        ReviewStatus status,
        List<CriterionScoreResponse> criteria,
        ReplyResponse reply,
        Instant createdAt,
        Instant updatedAt) {
}
