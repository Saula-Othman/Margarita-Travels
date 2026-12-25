package tn.esprit.mrgarita.reviews.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.mrgarita.reviews.config.CurrentUser;
import tn.esprit.mrgarita.reviews.dto.ReviewResponse;
import tn.esprit.mrgarita.reviews.entity.AgencyReply;
import tn.esprit.mrgarita.reviews.entity.ReplyAuthor;
import tn.esprit.mrgarita.reviews.entity.Review;
import tn.esprit.mrgarita.reviews.entity.ReviewStatus;
import tn.esprit.mrgarita.reviews.exception.ApiException;
import tn.esprit.mrgarita.reviews.messaging.ReviewCreatedEvent;
import tn.esprit.mrgarita.reviews.repository.ReviewRepository;
import tn.esprit.mrgarita.reviews.service.moderation.BadWordsFilter;

import java.util.Optional;

/** The agency reply under a review, written by a human agent or by the Gemini agent. */
@Service
@RequiredArgsConstructor
public class ReplyService {

    private final ReviewService reviewService;
    private final ReviewRepository reviewRepository;
    private final BadWordsFilter badWordsFilter;
    private final ReviewMapper mapper;

    /** A human agent writes or replaces the reply: it becomes an AGENT reply. */
    @Transactional
    public ReviewResponse reply(CurrentUser agent, Long reviewId, String content) {
        badWordsFilter.check(content);
        Review review = reviewService.get(reviewId);
        AgencyReply reply = review.getReply() != null ? review.getReply() : new AgencyReply();
        reply.setAuthorType(ReplyAuthor.AGENT);
        reply.setAgentId(agent.userId());
        reply.setContent(content.trim());
        reply.setLanguage(review.getOriginalLanguage());
        review.setReply(reply);
        review.getTranslations().clear();
        return mapper.toResponse(review, null);
    }

    @Transactional
    public void delete(Long reviewId) {
        Review review = reviewService.get(reviewId);
        if (review.getReply() == null) {
            throw ApiException.notFound("Review " + reviewId + " has no reply");
        }
        review.setReply(null);
        review.getTranslations().clear();
    }

    /** What the Gemini agent needs to answer this review again. */
    @Transactional(readOnly = true)
    public ReviewCreatedEvent aiInput(Long reviewId) {
        Review r = reviewService.get(reviewId);
        return new ReviewCreatedEvent(r.getId(), r.getOfferId(), r.getUserId(), r.getRating(), r.getComment(),
                r.getOriginalLanguage(), ReviewService.criteriaScores(r));
    }

    /**
     * Saves a reply written by Gemini. When {@code replaceAgentReply} is false (automatic run),
     * a reply already written by a human agent is kept.
     *
     * @return the saved review, or empty when nothing was saved
     */
    @Transactional
    public Optional<ReviewResponse> saveAiReply(Long reviewId, String content, String language,
                                                boolean replaceAgentReply) {
        Optional<Review> found = reviewRepository.findById(reviewId);
        if (found.isEmpty() || found.get().getStatus() == ReviewStatus.HIDDEN) {
            return Optional.empty();
        }
        Review review = found.get();
        if (!replaceAgentReply && review.getReply() != null && review.getReply().getAuthorType() == ReplyAuthor.AGENT) {
            return Optional.empty();
        }
        if (content == null || content.isBlank() || badWordsFilter.containsBadWord(content)) {
            return Optional.empty();
        }
        String text = content.trim();
        AgencyReply reply = review.getReply() != null ? review.getReply() : new AgencyReply();
        reply.setAuthorType(ReplyAuthor.AI);
        reply.setAgentId(null);
        reply.setContent(text.length() > 1000 ? text.substring(0, 1000) : text);
        reply.setLanguage(language);
        review.setReply(reply);
        review.getTranslations().clear();
        return Optional.of(mapper.toResponse(review, null));
    }
}
