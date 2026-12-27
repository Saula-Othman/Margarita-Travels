package tn.esprit.mrgarita.loyaltypromotions.dto;

/** data of booking.cancelled (Booking) and payment.refunded (Payment). refundPercent: part of the price given back, 0 to 100. */
public record BookingCancelledData(String bookingId, String userId, Integer refundPercent) {
}
