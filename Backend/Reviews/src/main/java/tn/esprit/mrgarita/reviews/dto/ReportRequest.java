package tn.esprit.mrgarita.reviews.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ReportRequest(
        @Schema(example = "Insultes envers le guide") @NotBlank @Size(max = 300) String reason) {
}
