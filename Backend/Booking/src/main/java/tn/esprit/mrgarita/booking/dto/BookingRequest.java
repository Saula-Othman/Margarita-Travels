package tn.esprit.mrgarita.booking.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record BookingRequest(
        @NotBlank String userId,
        @NotBlank String cancellationPolicyId,
        @NotEmpty @Valid List<BookingItemRequest> items
) {
}
