package tn.esprit.mrgarita.reviews.service;

import tn.esprit.mrgarita.reviews.config.CurrentUser;
import tn.esprit.mrgarita.reviews.dto.ReviewResponse;
import tn.esprit.mrgarita.reviews.entity.ReviewStatus;

/** Reports by users and the decision of an agent: keep (VISIBLE) or hide (HIDDEN). */
public interface ReportService {

    /** The review stays visible as REPORTED until an agent decides. */
    ReviewResponse report(CurrentUser user, Long reviewId, String reason);

    ReviewResponse changeStatus(Long reviewId, ReviewStatus status);
}
