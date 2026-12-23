package tn.esprit.mrgarita.margeritacataloge.dto;

import java.math.BigDecimal;

/** Answer used by Booking before it accepts a booking. */
public record AvailabilityResponse(Long id, boolean available, int availableSeats, BigDecimal price) {
}
