package tn.esprit.mrgarita.payment.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import tn.esprit.mrgarita.payment.dto.BookingDto;

/** Synchronous call to Booking through Eureka (service id: Booking). */
@FeignClient(name = "Booking")
public interface BookingClient {

    @GetMapping("/bookings/{id}")
    BookingDto getBooking(@PathVariable("id") Long id);
}
