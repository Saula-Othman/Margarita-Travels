package tn.esprit.mrgarita.reviews.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CriterionRequest(@Schema(example = "Propreté") @NotBlank @Size(max = 50) String name) {
}
