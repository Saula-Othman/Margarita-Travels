package tn.esprit.mrgarita.margeritacataloge.repository;

import tn.esprit.mrgarita.margeritacataloge.entity.Offer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

public interface OfferRepository extends JpaRepository<Offer, Long>, JpaSpecificationExecutor<Offer> {

    boolean existsByDestinationId(Long destinationId);

    /** Atomic: decreases the seats only if enough are left. Returns the number of rows updated (0 or 1). */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update Offer e set e.availableSeats = e.availableSeats - :seats where e.id = :id and e.availableSeats >= :seats")
    int reserveSeats(@Param("id") Long id, @Param("seats") int seats);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update Offer e set e.availableSeats = e.availableSeats + :seats where e.id = :id")
    int releaseSeats(@Param("id") Long id, @Param("seats") int seats);

    /** Changes only the rating, so it never overwrites the seats taken at the same moment. */
    @Transactional
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update Offer e set e.averageRating = :average, e.reviewCount = :count "
            + "where e.id = :id and (e.reviewCount <> :count or e.averageRating <> :average)")
    int saveRating(@Param("id") Long id, @Param("average") Double average, @Param("count") int count);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update Offer e set e.bookingCount = e.bookingCount + 1 where e.id = :id")
    int addBooking(@Param("id") Long id);
}
