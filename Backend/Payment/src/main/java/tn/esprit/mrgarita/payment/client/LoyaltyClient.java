package tn.esprit.mrgarita.payment.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import tn.esprit.mrgarita.payment.dto.PromoDto;

/** Synchronous call to Loyalty through Eureka: 404 if the code is unknown, 410 if it expired. */
@FeignClient(name = "Loyalty-Promotions", url = "${payment.loyalty-url:}")
public interface LoyaltyClient {

    @PostMapping("/promos/validate")
    PromoDto validate(@RequestBody PromoDto.Check request);
}
