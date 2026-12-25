package tn.esprit.mrgarita.reviews.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.mrgarita.reviews.dto.PageResponse;
import tn.esprit.mrgarita.reviews.dto.ReviewResponse;
import tn.esprit.mrgarita.reviews.dto.ReviewStatsResponse;
import tn.esprit.mrgarita.reviews.entity.Review;
import tn.esprit.mrgarita.reviews.entity.ReviewStatus;
import tn.esprit.mrgarita.reviews.exception.ApiException;
import tn.esprit.mrgarita.reviews.repository.ReviewRepository;
import tn.esprit.mrgarita.reviews.service.translation.TranslationService;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Reading reviews. Not read-only: a new translation is saved the first time it is asked for.
 */
@Service
@RequiredArgsConstructor
public class ReviewQueryService {

    /** HIDDEN reviews are never shown to visitors nor counted. */
    static final Set<ReviewStatus> PUBLIC = EnumSet.of(ReviewStatus.VISIBLE, ReviewStatus.REPORTED);
    private static final int MAX_PAGE_SIZE = 50;

    private final ReviewRepository reviewRepository;
    private final ReviewMapper mapper;

    @Transactional
    public ReviewResponse findById(Long id, String lang) {
        Review review = reviewRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Review " + id + " not found"));
        return mapper.toResponse(review, TranslationService.checkLanguage(lang));
    }

    /**
     * @param sort   recent (default), best or worst
     * @param rating only this number of stars, when given
     */
    @Transactional
    public PageResponse<ReviewResponse> findByOffer(Long offerId, int page, int size, String sort, Integer rating,
                                                    String lang) {
        String language = TranslationService.checkLanguage(lang);
        if (rating != null && (rating < 1 || rating > 5)) {
            throw ApiException.badRequest("rating must be between 1 and 5");
        }
        Pageable pageable = pageable(page, size, sort);
        Page<Review> reviews = rating == null
                ? reviewRepository.findByOfferIdAndStatusIn(offerId, PUBLIC, pageable)
                : reviewRepository.findByOfferIdAndStatusInAndRating(offerId, PUBLIC, rating, pageable);
        return PageResponse.of(reviews, r -> mapper.toResponse(r, language));
    }

    /** Moderation page: every review, or only one status (REPORTED to see what to check). */
    @Transactional
    public PageResponse<ReviewResponse> findAll(ReviewStatus status, int page, int size) {
        Pageable pageable = pageable(page, size, "recent");
        Page<Review> reviews = status == null ? reviewRepository.findAll(pageable)
                : reviewRepository.findByStatus(status, pageable);
        return PageResponse.of(reviews, r -> mapper.toResponse(r, null));
    }

    @Transactional(readOnly = true)
    public ReviewStatsResponse stats(Long offerId) {
        Map<Integer, Long> distribution = new LinkedHashMap<>();
        for (int stars = 5; stars >= 1; stars--) {
            distribution.put(stars, 0L);
        }
        long count = 0;
        long total = 0;
        for (Object[] row : reviewRepository.countByRating(offerId, PUBLIC)) {
            int stars = ((Number) row[0]).intValue();
            long n = ((Number) row[1]).longValue();
            distribution.put(stars, n);
            count += n;
            total += stars * n;
        }
        List<ReviewStatsResponse.CriterionAverage> criteria = new ArrayList<>();
        for (Object[] row : reviewRepository.averageByCriterion(offerId, PUBLIC)) {
            criteria.add(new ReviewStatsResponse.CriterionAverage(((Number) row[0]).longValue(), (String) row[1],
                    round(((Number) row[2]).doubleValue())));
        }
        double average = count == 0 ? 0 : round((double) total / count);
        return new ReviewStatsResponse(offerId, average, count, distribution, criteria);
    }

    private static Pageable pageable(int page, int size, String sort) {
        if (page < 0) {
            throw ApiException.badRequest("page must be 0 or more");
        }
        int pageSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        Sort order = switch (sort == null ? "recent" : sort.toLowerCase(Locale.ROOT)) {
            case "recent" -> Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"));
            case "best" -> Sort.by(Sort.Order.desc("rating"), Sort.Order.desc("createdAt"));
            case "worst" -> Sort.by(Sort.Order.asc("rating"), Sort.Order.desc("createdAt"));
            default -> throw ApiException.badRequest("sort must be recent, best or worst");
        };
        return PageRequest.of(page, pageSize, order);
    }

    private static double round(double value) {
        return Math.round(value * 10) / 10.0;
    }
}
