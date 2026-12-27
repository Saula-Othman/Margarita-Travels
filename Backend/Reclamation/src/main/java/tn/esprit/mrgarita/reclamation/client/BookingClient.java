package tn.esprit.mrgarita.reclamation.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;

@FeignClient(name = "Booking", url = "${reclamation.booking.url:}")
public interface BookingClient {
    @GetMapping("/bookings/{id}")
    BookingDetails lire(@PathVariable("id") String id, @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization);

    record BookingDetails(String id, String userId) {
    }
}
