package tn.esprit.mrgarita.booking.event;

/** "payment.done" or "payment.failed", sent by Payment. Only the fields that Booking needs. */
public record PaymentResultEvent(
        String eventId,
        String type,
        Data data
) {

    public record Data(String bookingId, String reason) {
    }
}
