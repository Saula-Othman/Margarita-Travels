package tn.esprit.mrgarita.reviews.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import tn.esprit.mrgarita.reviews.entity.ReviewStatus;

public record StatusRequest(@Schema(example = "HIDDEN") @NotNull ReviewStatus status) {
}
