package tn.esprit.mrgarita.reviews.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.mrgarita.reviews.config.CurrentUser;
import tn.esprit.mrgarita.reviews.dto.ReviewResponse;
import tn.esprit.mrgarita.reviews.entity.AgencyReply;
import tn.esprit.mrgarita.reviews.entity.Review;
import tn.esprit.mrgarita.reviews.exception.ApiException;
import tn.esprit.mrgarita.reviews.service.moderation.BadWordsFilter;

@Service
@RequiredArgsConstructor
public class ReplyServiceImpl implements ReplyService {

    private final ReviewService reviewService;
    private final BadWordsFilter badWordsFilter;
    private final ReviewMapper mapper;

    @Override
    @Transactional
    public ReviewResponse reply(CurrentUser agent, Long reviewId, String content) {
        badWordsFilter.check(content);
        Review review = reviewService.get(reviewId);
        AgencyReply reply = review.getReply() != null ? review.getReply() : new AgencyReply();
        reply.setAgentId(agent.userId());
        reply.setContent(content.trim());
        reply.setLanguage(review.getOriginalLanguage());
        review.setReply(reply);
        review.getTranslations().clear();
        return mapper.toResponse(review, null);
    }

    @Override
    @Transactional
    public void delete(Long reviewId) {
        Review review = reviewService.get(reviewId);
        if (review.getReply() == null) {
            throw ApiException.notFound("Review " + reviewId + " has no reply");
        }
        review.setReply(null);
        review.getTranslations().clear();
    }
}
