package tn.esprit.mrgarita.loyaltypromotions.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tn.esprit.mrgarita.loyaltypromotions.dto.PromoCodeRequest;
import tn.esprit.mrgarita.loyaltypromotions.dto.PromoCodeResponse;
import tn.esprit.mrgarita.loyaltypromotions.dto.PromoValidateRequest;
import tn.esprit.mrgarita.loyaltypromotions.dto.PromoValidateResponse;
import tn.esprit.mrgarita.loyaltypromotions.service.PromoService;

/**
 * Through the gateway: /loyalty-promotions/promos.
 * The ADMIN role for POST /promos is checked by the gateway (SecurityConfig).
 */
@RestController
@RequestMapping("/promos")
@RequiredArgsConstructor
public class PromoController {

    private final PromoService promoService;

    /** List of all codes, for the admin page (ADMIN). */
    @GetMapping
    public List<PromoCodeResponse> list() {
        return promoService.list();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PromoCodeResponse create(@Valid @RequestBody PromoCodeRequest request) {
        return promoService.create(request);
    }

    @PostMapping("/validate")
    public PromoValidateResponse validate(@Valid @RequestBody PromoValidateRequest request) {
        return promoService.validate(request.code());
    }
}
