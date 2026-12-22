package tn.esprit.mrgarita.payment.dto;

import java.math.BigDecimal;

/** Subset of the Booking response that Payment needs (see API contract: GET /bookings/{id}). */
public record BookingDto(Long id, Long userId, BigDecimal totalPrice, String status, java.time.LocalDate departureDate) {
    public BookingDto(Long id,Long userId,BigDecimal totalPrice,String status){
        this(id,userId,totalPrice,status,null);
    }
}
