package tn.esprit.mrgarita.margeritacataloge.service;

import tn.esprit.mrgarita.margeritacataloge.config.CurrentUser;
import tn.esprit.mrgarita.margeritacataloge.dto.AvailabilityResponse;
import tn.esprit.mrgarita.margeritacataloge.dto.OfferRequest;
import tn.esprit.mrgarita.margeritacataloge.dto.OfferResponse;
import tn.esprit.mrgarita.margeritacataloge.entity.OfferSort;
import tn.esprit.mrgarita.margeritacataloge.entity.OfferType;

import java.math.BigDecimal;
import java.util.List;

public interface OfferService {

    /** Every filter is optional. */
    List<OfferResponse> search(String q, OfferType type, Long destinationId,
                               BigDecimal minPrice, BigDecimal maxPrice, Boolean available, OfferSort sort);

    OfferResponse findById(Long id);

    OfferResponse create(OfferRequest request, CurrentUser user);

    OfferResponse update(Long id, OfferRequest request, CurrentUser user);

    void delete(Long id, CurrentUser user);

    /** Tells Booking if enough seats are left. */
    AvailabilityResponse checkAvailability(Long id, int seats);

    /** Takes seats (409 if not enough). Called by Booking when a booking is made. */
    OfferResponse reserveSeats(Long id, int seats);

    /** Gives seats back. Called by Booking when a booking is cancelled. */
    OfferResponse releaseSeats(Long id, int seats);
}
