package tn.esprit.mrgarita.reviews.service;

import tn.esprit.mrgarita.reviews.config.CurrentUser;
import tn.esprit.mrgarita.reviews.dto.ReviewResponse;

/** The reply of the agency under a review, written by an agent or an admin. */
public interface ReplyService {

    /** Writes the reply, or replaces the one already there. */
    ReviewResponse reply(CurrentUser agent, Long reviewId, String content);

    void delete(Long reviewId);
}
