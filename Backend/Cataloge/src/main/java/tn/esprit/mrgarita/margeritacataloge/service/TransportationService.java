package tn.esprit.mrgarita.margeritacataloge.service;

import tn.esprit.mrgarita.margeritacataloge.config.CurrentUser;
import tn.esprit.mrgarita.margeritacataloge.dto.AvailabilityResponse;
import tn.esprit.mrgarita.margeritacataloge.dto.TransportationRequest;
import tn.esprit.mrgarita.margeritacataloge.dto.TransportationResponse;
import tn.esprit.mrgarita.margeritacataloge.entity.TransportMode;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public interface TransportationService {

    /** Every filter is optional. departureAfter keeps trips leaving at or after that moment. */
    List<TransportationResponse> search(TransportMode mode, Long departureId, Long arrivalId,
                                        Instant departureAfter, BigDecimal minPrice,
                                        BigDecimal maxPrice, Boolean available);

    TransportationResponse findById(Long id);

    TransportationResponse create(TransportationRequest request, CurrentUser user);

    TransportationResponse update(Long id, TransportationRequest request, CurrentUser user);

    void delete(Long id, CurrentUser user);

    /** Tells Booking if enough seats are left. */
    AvailabilityResponse checkAvailability(Long id, int seats);

    /** Takes seats (409 if not enough). Called by Booking when a booking is made. */
    TransportationResponse reserveSeats(Long id, int seats);

    /** Gives seats back. Called by Booking when a booking is cancelled. */
    TransportationResponse releaseSeats(Long id, int seats);
}
