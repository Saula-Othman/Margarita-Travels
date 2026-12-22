package tn.esprit.mrgarita.booking.event;

import java.math.BigDecimal;

public record PaymentRequestEvent(
        String bookingId,
        String clientId,
        BigDecimal amount,
        String currency
) {
}
