package tn.esprit.mrgarita.booking.dto;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.LocalDate;

public record BookingItemRequest(
        @NotBlank String offerId,
        @NotNull @Positive Integer quantity,
        @NotNull @FutureOrPresent LocalDate startDate
) {
}
