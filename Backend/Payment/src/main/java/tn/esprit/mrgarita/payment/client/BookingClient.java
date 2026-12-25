package tn.esprit.mrgarita.payment.client;

import java.util.UUID;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import tn.esprit.mrgarita.payment.dto.BookingDto;

/** Synchronous call to Booking through Eureka (service id: Booking). */
@FeignClient(name = "Booking", url = "${payment.booking-url:}")
public interface BookingClient {

    @GetMapping("/api/bookings/{id}")
    tn.esprit.mrgarita.payment.dto.LegacyBooking getLegacyBooking(@PathVariable("id") UUID id);

    @GetMapping("/bookings/{id}")
    BookingDto getBooking(@PathVariable("id") UUID id);
}
