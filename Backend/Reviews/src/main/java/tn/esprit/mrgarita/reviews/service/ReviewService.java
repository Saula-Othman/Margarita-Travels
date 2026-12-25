package tn.esprit.mrgarita.reviews.service;

import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.mrgarita.reviews.config.CurrentUser;
import tn.esprit.mrgarita.reviews.dto.CriterionScoreRequest;
import tn.esprit.mrgarita.reviews.dto.EligibleOfferResponse;
import tn.esprit.mrgarita.reviews.dto.ReviewRequest;
import tn.esprit.mrgarita.reviews.dto.ReviewResponse;
import tn.esprit.mrgarita.reviews.entity.Criterion;
import tn.esprit.mrgarita.reviews.entity.Review;
import tn.esprit.mrgarita.reviews.entity.ReviewCriterionRating;
import tn.esprit.mrgarita.reviews.entity.ReviewEligibility;
import tn.esprit.mrgarita.reviews.entity.ReviewStatus;
import tn.esprit.mrgarita.reviews.exception.ApiException;
import tn.esprit.mrgarita.reviews.messaging.ReviewCreatedEvent;
import tn.esprit.mrgarita.reviews.repository.CriterionRepository;
import tn.esprit.mrgarita.reviews.repository.ReviewEligibilityRepository;
import tn.esprit.mrgarita.reviews.repository.ReviewRepository;
import tn.esprit.mrgarita.reviews.service.moderation.BadWordsFilter;
import tn.esprit.mrgarita.reviews.service.translation.TranslationService;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/** Writing reviews: add, edit, delete, plus "my reviews" and "what can I review". */
@Service
@RequiredArgsConstructor
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final ReviewEligibilityRepository eligibilityRepository;
    private final CriterionRepository criterionRepository;
    private final BadWordsFilter badWordsFilter;
    private final TranslationService translationService;
    private final ReviewMapper mapper;
    private final ApplicationEventPublisher events;

    @Transactional
    public ReviewResponse create(CurrentUser user, ReviewRequest request) {
        badWordsFilter.check(request.comment());
        if (reviewRepository.existsByUserIdAndOfferId(user.userId(), request.offerId())) {
            throw ApiException.conflict("You already reviewed offer " + request.offerId());
        }
        ReviewEligibility eligibility = eligibilityRepository
                .findByUserIdAndOfferIdOrderByCompletedAtDesc(user.userId(), request.offerId()).stream()
                .filter(e -> !reviewRepository.existsByEligibilityId(e.getId()))
                .findFirst()
                .orElseThrow(() -> ApiException.forbidden("You can review this offer after your trip."));

        Review review = new Review();
        review.setUserId(user.userId());
        review.setOfferId(request.offerId());
        review.setEligibility(eligibility);
        review.setRating(request.rating());
        review.setComment(clean(request.comment()));
        review.setOriginalLanguage(translationService.detect(review.getComment()));
        applyCriteria(review, request.criteria());
        Review saved = reviewRepository.save(review);

        events.publishEvent(new ReviewCreatedEvent(saved.getId(), saved.getOfferId(), saved.getUserId(),
                saved.getRating(), saved.getComment(), saved.getOriginalLanguage(), criteriaScores(saved)));
        return mapper.toResponse(saved, null);
    }

    @Transactional
    public ReviewResponse update(CurrentUser user, Long id, ReviewRequest request) {
        Review review = get(id);
        if (!review.getUserId().equals(user.userId())) {
            throw ApiException.forbidden("You can only edit your own review");
        }
        if (!review.getOfferId().equals(request.offerId())) {
            throw ApiException.badRequest("offerId cannot change");
        }
        badWordsFilter.check(request.comment());
        String comment = clean(request.comment());
        boolean textChanged = !Objects.equals(comment, review.getComment());
        review.setRating(request.rating());
        review.setComment(comment);
        if (textChanged) {
            review.setOriginalLanguage(translationService.detect(comment));
            review.getTranslations().clear();
        }
        applyCriteria(review, request.criteria());
        return mapper.toResponse(review, null);
    }

    /** The author, an agent or an admin can delete. Reports, reply, scores and translations go with it. */
    @Transactional
    public void delete(CurrentUser user, Long id) {
        Review review = get(id);
        if (!review.getUserId().equals(user.userId()) && !user.isStaff()) {
            throw ApiException.forbidden("You can only delete your own review");
        }
        reviewRepository.delete(review);
    }

    @Transactional
    public List<ReviewResponse> findMine(CurrentUser user, String lang) {
        return reviewRepository.findByUserIdOrderByCreatedAtDesc(user.userId()).stream()
                .map(r -> mapper.toResponse(r, lang)).toList();
    }

    /** Offers I travelled on and did not review yet. */
    @Transactional(readOnly = true)
    public List<EligibleOfferResponse> findEligible(CurrentUser user) {
        Map<Long, EligibleOfferResponse> byOffer = new LinkedHashMap<>();
        for (ReviewEligibility e : eligibilityRepository.findByUserIdOrderByCompletedAtDesc(user.userId())) {
            if (!byOffer.containsKey(e.getOfferId())
                    && !reviewRepository.existsByUserIdAndOfferId(user.userId(), e.getOfferId())) {
                byOffer.put(e.getOfferId(), new EligibleOfferResponse(e.getOfferId(), e.getBookingId(),
                        e.getCompletedAt()));
            }
        }
        return List.copyOf(byOffer.values());
    }

    /** Called when Cataloge deletes an offer. */
    @Transactional
    public int hideReviewsOfOffer(Long offerId) {
        return reviewRepository.updateStatusByOfferId(offerId, ReviewStatus.HIDDEN);
    }

    Review get(Long id) {
        return reviewRepository.findById(id).orElseThrow(() -> ApiException.notFound("Review " + id + " not found"));
    }

    /**
     * Sets the scores by criterion. Existing rows are updated in place, so the unique constraint
     * (review, criterion) is never hit when a client edits the same criteria again.
     */
    private void applyCriteria(Review review, List<CriterionScoreRequest> requested) {
        List<CriterionScoreRequest> list = requested == null ? List.of() : requested;
        Set<Long> ids = list.stream().map(CriterionScoreRequest::criterionId).collect(Collectors.toSet());
        if (ids.size() != list.size()) {
            throw ApiException.badRequest("A criterion is scored only once");
        }
        Map<Long, Criterion> criteria = new HashMap<>();
        for (Criterion c : criterionRepository.findAllById(ids)) {
            criteria.put(c.getId(), c);
        }
        for (Long criterionId : ids) {
            Criterion c = criteria.get(criterionId);
            if (c == null || !c.isActive()) {
                throw ApiException.badRequest("Criterion " + criterionId + " does not exist");
            }
        }
        review.getCriterionRatings().removeIf(r -> !ids.contains(r.getCriterion().getId()));
        for (CriterionScoreRequest score : list) {
            review.getCriterionRatings().stream()
                    .filter(r -> r.getCriterion().getId().equals(score.criterionId()))
                    .findFirst()
                    .ifPresentOrElse(r -> r.setScore(score.score()), () -> review.getCriterionRatings()
                            .add(new ReviewCriterionRating(review, criteria.get(score.criterionId()), score.score())));
        }
    }

    static Map<String, Integer> criteriaScores(Review review) {
        Map<String, Integer> scores = new LinkedHashMap<>();
        review.getCriterionRatings().forEach(r -> scores.put(r.getCriterion().getName(), r.getScore()));
        return scores;
    }

    private static String clean(String comment) {
        return comment == null || comment.isBlank() ? null : comment.trim();
    }
}
