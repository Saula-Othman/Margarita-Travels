package tn.esprit.mrgarita.reviews.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.mrgarita.reviews.entity.ReviewReport;

public interface ReviewReportRepository extends JpaRepository<ReviewReport, Long> {

    boolean existsByReviewIdAndReporterId(Long reviewId, String reporterId);

    long countByReviewId(Long reviewId);
}
