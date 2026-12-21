package tn.esprit.mrgarita.loyaltypromotions.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.esprit.mrgarita.loyaltypromotions.dto.LoyaltyAccountResponse;
import tn.esprit.mrgarita.loyaltypromotions.service.LoyaltyService;

/** Through the gateway: GET /loyalty-promotions/loyalty/{userId} */
@RestController
@RequestMapping("/loyalty")
@RequiredArgsConstructor
public class LoyaltyController {

    private final LoyaltyService loyaltyService;

    @GetMapping("/{userId}")
    public LoyaltyAccountResponse getBalance(@PathVariable Long userId) {
        return loyaltyService.getAccount(userId);
    }
}
