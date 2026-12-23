package tn.esprit.mrgarita.booking.event;

public record PaymentResultEvent(
        String bookingId,
        boolean success,
        String reason
) {
}
