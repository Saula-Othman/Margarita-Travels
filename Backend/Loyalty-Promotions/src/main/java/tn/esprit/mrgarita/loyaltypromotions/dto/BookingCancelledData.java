package tn.esprit.mrgarita.loyaltypromotions.dto;

/** data of the booking.cancelled event, published by Booking. refundPercent: part of the price given back, 0 to 100. */
public record BookingCancelledData(String bookingId, String userId, Integer refundPercent) {
}
