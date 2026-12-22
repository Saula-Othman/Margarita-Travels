package tn.esprit.mrgarita.margeritacataloge.dto;

import jakarta.validation.constraints.NotBlank;

public record DestinationRequest(
        @NotBlank String country,
        @NotBlank String city,
        @NotBlank String userId) {
}
