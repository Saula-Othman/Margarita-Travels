package tn.esprit.mrgarita.loyaltypromotions.dto;

import java.math.BigDecimal;

/** data of the payment.done event, published by Payment (bookingId is a UUID, userId the Keycloak sub). */
public record PaymentDoneData(Long paymentId, String bookingId, String userId, BigDecimal amount) {
}
