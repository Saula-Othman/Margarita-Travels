package tn.esprit.mrgarita.reviews.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Body of POST and PUT /reviews. The author comes from the token, never from the body. */
public record ReviewRequest(
        @Schema(example = "12") @NotNull @Positive Long offerId,
        @Schema(example = "5") @NotNull @Min(1) @Max(5) Integer rating,
        @Schema(example = "Super voyage, hôtel parfait !") @Size(max = 1000) String comment,
        @Valid List<CriterionScoreRequest> criteria) {
}
