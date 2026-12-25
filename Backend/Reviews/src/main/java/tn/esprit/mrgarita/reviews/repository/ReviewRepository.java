package tn.esprit.mrgarita.reviews.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.esprit.mrgarita.reviews.entity.Review;
import tn.esprit.mrgarita.reviews.entity.ReviewStatus;

import java.util.Collection;
import java.util.List;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    boolean existsByUserIdAndOfferId(String userId, Long offerId);

    boolean existsByEligibilityId(Long eligibilityId);

    Page<Review> findByOfferIdAndStatusIn(Long offerId, Collection<ReviewStatus> statuses, Pageable pageable);

    Page<Review> findByOfferIdAndStatusInAndRating(Long offerId, Collection<ReviewStatus> statuses, int rating,
                                                   Pageable pageable);

    Page<Review> findByStatus(ReviewStatus status, Pageable pageable);

    List<Review> findByUserIdOrderByCreatedAtDesc(String userId);

    /** One row per star value: [rating, count]. */
    @Query("select r.rating, count(r) from Review r where r.offerId = :offerId and r.status in :statuses group by r.rating")
    List<Object[]> countByRating(@Param("offerId") Long offerId, @Param("statuses") Collection<ReviewStatus> statuses);

    /** One row per criterion: [criterionId, name, average score]. */
    @Query("select c.criterion.id, c.criterion.name, avg(c.score) from ReviewCriterionRating c "
            + "where c.review.offerId = :offerId and c.review.status in :statuses "
            + "group by c.criterion.id, c.criterion.name order by c.criterion.name")
    List<Object[]> averageByCriterion(@Param("offerId") Long offerId,
                                      @Param("statuses") Collection<ReviewStatus> statuses);

    /** Used when Cataloge deletes an offer. */
    @Modifying
    @Query("update Review r set r.status = :status where r.offerId = :offerId")
    int updateStatusByOfferId(@Param("offerId") Long offerId, @Param("status") ReviewStatus status);
}
