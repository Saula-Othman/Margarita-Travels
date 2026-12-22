package tn.esprit.mrgarita.booking.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record BookingItemResponse(
        String id,
        String offerId,
        Integer quantity,
        BigDecimal unitPrice,
        LocalDate startDate
) {
}
