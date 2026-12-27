package tn.esprit.mrgarita.margeritacataloge.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.mrgarita.margeritacataloge.entity.CompletedTrip;

public interface CompletedTripRepository extends JpaRepository<CompletedTrip, Long> {

    boolean existsByBookingIdAndOfferId(String bookingId, Long offerId);
}
