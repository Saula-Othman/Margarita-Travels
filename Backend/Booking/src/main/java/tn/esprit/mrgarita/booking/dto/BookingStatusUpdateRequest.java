package tn.esprit.mrgarita.booking.dto;

import jakarta.validation.constraints.NotNull;
import tn.esprit.mrgarita.booking.entity.BookingStatus;

public record BookingStatusUpdateRequest(
        @NotNull BookingStatus status
) {
}
