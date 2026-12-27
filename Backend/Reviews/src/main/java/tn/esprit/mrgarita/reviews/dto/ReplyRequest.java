package tn.esprit.mrgarita.reviews.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ReplyRequest(
        @Schema(example = "Merci pour votre avis, au plaisir de vous revoir !") @NotBlank @Size(max = 1000)
        String content) {
}
