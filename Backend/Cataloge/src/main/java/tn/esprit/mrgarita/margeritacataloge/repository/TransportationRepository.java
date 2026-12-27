package tn.esprit.mrgarita.margeritacataloge.repository;

import tn.esprit.mrgarita.margeritacataloge.entity.Transportation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;

public interface TransportationRepository
        extends JpaRepository<Transportation, Long>, JpaSpecificationExecutor<Transportation> {

    boolean existsByDepartureTimeAfter(Instant time);

    boolean existsByDepartureDestinationIdOrArrivalDestinationId(Long departureId, Long arrivalId);

    /** Atomic: decreases the seats only if enough are left. Returns the number of rows updated (0 or 1). */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update Transportation e set e.availableSeats = e.availableSeats - :seats where e.id = :id and e.availableSeats >= :seats")
    int reserveSeats(@Param("id") Long id, @Param("seats") int seats);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update Transportation e set e.availableSeats = e.availableSeats + :seats where e.id = :id")
    int releaseSeats(@Param("id") Long id, @Param("seats") int seats);
}
