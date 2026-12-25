package tn.esprit.mrgarita.reviews.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record CriterionScoreRequest(
        @Schema(example = "1") @NotNull Long criterionId,
        @Schema(example = "4") @NotNull @Min(1) @Max(5) Integer score) {
}
