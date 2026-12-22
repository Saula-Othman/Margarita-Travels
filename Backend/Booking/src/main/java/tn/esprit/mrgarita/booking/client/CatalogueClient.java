package tn.esprit.mrgarita.booking.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import tn.esprit.mrgarita.booking.dto.OfferResponse;

@FeignClient(name = "catalogue")
public interface CatalogueClient {

    @GetMapping("/api/offers/{id}")
    OfferResponse getOffer(@PathVariable("id") String id);
}
