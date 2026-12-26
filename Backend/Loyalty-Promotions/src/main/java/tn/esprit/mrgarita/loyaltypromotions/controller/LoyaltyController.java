package tn.esprit.mrgarita.loyaltypromotions.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.esprit.mrgarita.loyaltypromotions.dto.LoyaltyAccountResponse;
import tn.esprit.mrgarita.loyaltypromotions.exception.ForbiddenException;
import tn.esprit.mrgarita.loyaltypromotions.service.LoyaltyService;

/**
 * Through the gateway: /loyalty-promotions/loyalty/...
 * The user id is the Keycloak subject (the "sub" claim of the JWT), so the
 * authenticated name of the caller is also the id of the loyalty account.
 */
@RestController
@RequestMapping("/loyalty")
@RequiredArgsConstructor
public class LoyaltyController {

    private final LoyaltyService loyaltyService;

    /** Balance of the caller. */
    @GetMapping("/me")
    public LoyaltyAccountResponse getMyBalance(Authentication authentication) {
        return loyaltyService.getAccount(authentication.getName());
    }

    /** Balance of a given user: only the owner or an ADMIN. */
    @GetMapping("/{userId}")
    public LoyaltyAccountResponse getBalance(@PathVariable String userId, Authentication authentication) {
        boolean owner = userId.equals(authentication.getName());
        boolean admin = authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
        if (!owner && !admin) {
            throw new ForbiddenException("You can only read your own loyalty balance");
        }
        return loyaltyService.getAccount(userId);
    }
}
