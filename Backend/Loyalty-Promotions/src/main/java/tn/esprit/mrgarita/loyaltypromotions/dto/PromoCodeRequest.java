package tn.esprit.mrgarita.loyaltypromotions.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.time.Instant;

/** Body of POST /promos (ADMIN). */
public record PromoCodeRequest(
        @NotBlank
        @Pattern(regexp = "^[A-Za-z0-9_-]{3,32}$", message = "must be 3 to 32 letters, digits, - or _")
        String code,

        @NotNull @Min(1) @Max(100)
        Integer discountPct,

        @NotNull @Future
        Instant expiresAt) {
}
