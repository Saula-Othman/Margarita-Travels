package tn.esprit.mrgarita.payment.dto;

import jakarta.validation.constraints.NotNull;
import tn.esprit.mrgarita.payment.entity.PaymentMethod;

/**
 * The amount and the user are NOT sent by the client: Payment reads them
 * from Booking, so a client cannot pay a wrong amount or for someone else.
 */
public record PaymentRequest(
        @NotNull Long bookingId,
        @NotNull PaymentMethod method,
        /** Simulation only, never stored. A card ending with 0000 is declined. */
        String cardNumber
) {}
