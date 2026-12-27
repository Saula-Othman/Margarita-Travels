package tn.esprit.mrgarita.reviews.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.mrgarita.reviews.entity.ReviewTranslation;

import java.util.Optional;

public interface ReviewTranslationRepository extends JpaRepository<ReviewTranslation, Long> {

    Optional<ReviewTranslation> findByReviewIdAndLanguage(Long reviewId, String language);
}
