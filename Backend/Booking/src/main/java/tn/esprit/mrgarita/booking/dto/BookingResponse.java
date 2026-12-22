package tn.esprit.mrgarita.booking.dto;

import tn.esprit.mrgarita.booking.entity.BookingStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record BookingResponse(
        String id,
        String clientId,
        BookingStatus status,
        BigDecimal totalAmount,
        LocalDateTime createdAt,
        String cancellationPolicyId,
        List<BookingItemResponse> items
) {
}
