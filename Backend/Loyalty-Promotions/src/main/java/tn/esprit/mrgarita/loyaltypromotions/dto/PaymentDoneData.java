package tn.esprit.mrgarita.loyaltypromotions.dto;

import java.math.BigDecimal;

/** data of the payment.done event, published by Payment. */
public record PaymentDoneData(Long paymentId, Long bookingId, String userId, BigDecimal amount) {
}
