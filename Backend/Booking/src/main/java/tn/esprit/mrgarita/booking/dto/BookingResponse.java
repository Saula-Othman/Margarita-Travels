package tn.esprit.mrgarita.booking.dto;

import tn.esprit.mrgarita.booking.entity.BookingStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Instant;
import java.util.List;

public record BookingResponse(
        String id,
        String userId,
        BookingStatus status,
        BigDecimal totalPrice,
        Instant createdAt,
        LocalDate departureDate,
        String cancellationPolicyId,
        List<BookingItemResponse> items
) {
}
