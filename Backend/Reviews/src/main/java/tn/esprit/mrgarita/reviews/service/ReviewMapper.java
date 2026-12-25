package tn.esprit.mrgarita.reviews.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tn.esprit.mrgarita.reviews.dto.CriterionScoreResponse;
import tn.esprit.mrgarita.reviews.dto.ReplyResponse;
import tn.esprit.mrgarita.reviews.dto.ReviewResponse;
import tn.esprit.mrgarita.reviews.entity.AgencyReply;
import tn.esprit.mrgarita.reviews.entity.Review;
import tn.esprit.mrgarita.reviews.entity.ReviewTranslation;
import tn.esprit.mrgarita.reviews.service.translation.TranslationService;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Entity -> DTO, with the translation when ?lang= asks for one. Called inside a transaction. */
@Component
@RequiredArgsConstructor
public class ReviewMapper {

    private final TranslationService translationService;

    public ReviewResponse toResponse(Review review, String lang) {
        Optional<ReviewTranslation> translation = translationService.translate(review, lang);
        String comment = translation.map(ReviewTranslation::getComment).orElse(review.getComment());
        String language = translation.isPresent() ? lang : review.getOriginalLanguage();

        AgencyReply reply = review.getReply();
        ReplyResponse replyResponse = null;
        if (reply != null) {
            String content = translation.map(ReviewTranslation::getReply).orElse(reply.getContent());
            replyResponse = new ReplyResponse(reply.getAuthorType(), reply.getAgentId(), content,
                    translation.isPresent() && translation.get().getReply() != null ? lang : reply.getLanguage(),
                    reply.getCreatedAt(), reply.getUpdatedAt());
        }

        List<CriterionScoreResponse> criteria = review.getCriterionRatings().stream()
                .map(r -> new CriterionScoreResponse(r.getCriterion().getId(), r.getCriterion().getName(), r.getScore()))
                .sorted(Comparator.comparing(CriterionScoreResponse::name))
                .toList();

        return new ReviewResponse(review.getId(), review.getUserId(), review.getOfferId(), review.getRating(),
                comment, language, review.getOriginalLanguage(), translation.isPresent(), review.getStatus(),
                criteria, replyResponse, review.getCreatedAt(), review.getUpdatedAt());
    }
}
