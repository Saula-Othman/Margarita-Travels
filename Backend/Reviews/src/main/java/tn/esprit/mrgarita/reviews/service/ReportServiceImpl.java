package tn.esprit.mrgarita.reviews.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.mrgarita.reviews.config.CurrentUser;
import tn.esprit.mrgarita.reviews.dto.ReviewResponse;
import tn.esprit.mrgarita.reviews.entity.Review;
import tn.esprit.mrgarita.reviews.entity.ReviewReport;
import tn.esprit.mrgarita.reviews.entity.ReviewStatus;
import tn.esprit.mrgarita.reviews.exception.ApiException;
import tn.esprit.mrgarita.reviews.repository.ReviewReportRepository;

@Service
@RequiredArgsConstructor
public class ReportServiceImpl implements ReportService {

    private final ReviewService reviewService;
    private final ReviewReportRepository reportRepository;
    private final ReviewMapper mapper;

    @Override
    @Transactional
    public ReviewResponse report(CurrentUser user, Long reviewId, String reason) {
        Review review = reviewService.get(reviewId);
        if (review.getUserId().equals(user.userId())) {
            throw ApiException.badRequest("You cannot report your own review");
        }
        if (reportRepository.existsByReviewIdAndReporterId(reviewId, user.userId())) {
            throw ApiException.conflict("You already reported this review");
        }
        ReviewReport report = new ReviewReport();
        report.setReview(review);
        report.setReporterId(user.userId());
        report.setReason(reason.trim());
        review.getReports().add(report);
        if (review.getStatus() == ReviewStatus.VISIBLE) {
            review.setStatus(ReviewStatus.REPORTED);
        }
        return mapper.toResponse(review, null);
    }

    @Override
    @Transactional
    public ReviewResponse changeStatus(Long reviewId, ReviewStatus status) {
        if (status == ReviewStatus.REPORTED) {
            throw ApiException.badRequest("status must be VISIBLE or HIDDEN");
        }
        Review review = reviewService.get(reviewId);
        review.setStatus(status);
        return mapper.toResponse(review, null);
    }
}
