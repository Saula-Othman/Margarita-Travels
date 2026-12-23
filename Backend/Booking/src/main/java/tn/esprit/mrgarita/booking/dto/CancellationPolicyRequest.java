package tn.esprit.mrgarita.booking.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record CancellationPolicyRequest(
        @NotNull @PositiveOrZero Integer deadlineHours,
        @NotNull @Min(0) @Max(100) Integer refundPercent
) {
}
