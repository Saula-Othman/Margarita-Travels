package tn.esprit.mrgarita.payment.dto;

import java.util.UUID;
import jakarta.validation.constraints.NotNull;
import tn.esprit.mrgarita.payment.entity.PaymentMethod;

/**
 * The amount and the user are NOT sent by the client: Payment reads them
 * from Booking, so a client cannot pay a wrong amount or for someone else.
 */
public record PaymentRequest(
        @NotNull UUID bookingId,
        @NotNull PaymentMethod method,
        /** Simulation only, never stored. A card ending with 0000 is declined. */
        String cardNumber,
        @jakarta.validation.constraints.Min(1) @jakarta.validation.constraints.Max(4) Integer installments,
        Integer installmentNumber, String currency,
        /** Optional, only with the first installment. Loyalty checks it. */
        @jakarta.validation.constraints.Size(max = 32) String promoCode
) {
    public PaymentRequest(UUID id,PaymentMethod method,String card){
        this(id,method,card,null,null,null,null);
    }
}
