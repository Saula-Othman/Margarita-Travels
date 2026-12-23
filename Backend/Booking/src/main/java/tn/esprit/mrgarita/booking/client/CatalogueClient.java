package tn.esprit.mrgarita.booking.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import tn.esprit.mrgarita.booking.dto.OfferResponse;
import tn.esprit.mrgarita.booking.dto.SeatsRequest;

@FeignClient(name = "cataloge")
public interface CatalogueClient {

    @GetMapping("/offers/{id}/availability")
    OfferResponse getOffer(@PathVariable("id") String id, @RequestParam("seats") int seats);

    @PatchMapping("/offers/{id}/reserve")
    void reserveSeats(@PathVariable("id") String id, @RequestBody SeatsRequest request);

    @PatchMapping("/offers/{id}/release")
    void releaseSeats(@PathVariable("id") String id, @RequestBody SeatsRequest request);
}
