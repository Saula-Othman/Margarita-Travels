package tn.esprit.mrgarita.reviews.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.mrgarita.reviews.entity.ReviewEligibility;

import java.util.List;

public interface ReviewEligibilityRepository extends JpaRepository<ReviewEligibility, Long> {

    boolean existsByBookingIdAndOfferId(String bookingId, Long offerId);

    List<ReviewEligibility> findByUserIdAndOfferIdOrderByCompletedAtDesc(String userId, Long offerId);

    List<ReviewEligibility> findByUserIdOrderByCompletedAtDesc(String userId);
}
