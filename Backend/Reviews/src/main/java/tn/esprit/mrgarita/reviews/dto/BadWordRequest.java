package tn.esprit.mrgarita.reviews.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import tn.esprit.mrgarita.reviews.entity.WordLanguage;

public record BadWordRequest(
        @Schema(example = "nul") @NotBlank @Size(max = 100) String word,
        @Schema(example = "FR") @NotNull WordLanguage language) {
}
