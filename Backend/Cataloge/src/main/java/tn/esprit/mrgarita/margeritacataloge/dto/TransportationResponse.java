package tn.esprit.mrgarita.margeritacataloge.dto;

import tn.esprit.mrgarita.margeritacataloge.entity.TransportMode;

import java.math.BigDecimal;
import java.time.Instant;

public record TransportationResponse(
        Long id,
        TransportMode mode,
        String company,
        DestinationResponse departureDestination,
        DestinationResponse arrivalDestination,
        Instant departureTime,
        Instant arrivalTime,
        BigDecimal price,
        int availableSeats,
        String userId,
        Instant createdAt) {
}
