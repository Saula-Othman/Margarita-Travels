package tn.esprit.mrgarita.margeritacataloge.dto;

import tn.esprit.mrgarita.margeritacataloge.entity.TransportMode;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.Instant;

public record TransportationRequest(
        @NotNull TransportMode mode,
        @NotBlank String company,
        @NotNull Long departureDestinationId,
        @NotNull Long arrivalDestinationId,
        @NotNull Instant departureTime,
        @NotNull Instant arrivalTime,
        @NotNull @DecimalMin(value = "0.0", inclusive = false) BigDecimal price,
        @Min(0) int availableSeats,
        @NotBlank String userId) {
}
