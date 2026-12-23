package tn.esprit.mrgarita.booking.dto;

import tn.esprit.mrgarita.booking.entity.BookingStatus;

import java.math.BigDecimal;

public record CancellationResponse(
        String bookingId,
        BookingStatus status,
        Integer refundPercent,
        BigDecimal refundAmount
) {
}
