package tn.esprit.mrgarita.margeritacataloge.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/** Synchronous call to Reviews through Eureka. This address is public, so no token is sent. */
@FeignClient(name = "Reviews")
public interface ReviewsClient {

    @GetMapping("/offers/{offerId}/reviews/stats")
    ReviewStats getStats(@PathVariable("offerId") Long offerId);

    /** Only the fields that Cataloge needs. */
    record ReviewStats(double average, int count) {
    }
}
