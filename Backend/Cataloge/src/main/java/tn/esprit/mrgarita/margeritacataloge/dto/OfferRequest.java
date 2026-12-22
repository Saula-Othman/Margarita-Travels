package tn.esprit.mrgarita.margeritacataloge.dto;

import tn.esprit.mrgarita.margeritacataloge.entity.OfferType;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record OfferRequest(
        @NotBlank String title,
        @NotNull OfferType type,
        @NotNull @DecimalMin(value = "0.0", inclusive = false) BigDecimal price,
        @Min(0) int availableSeats,
        @NotNull Long destinationId,
        @NotBlank String userId) {
}
