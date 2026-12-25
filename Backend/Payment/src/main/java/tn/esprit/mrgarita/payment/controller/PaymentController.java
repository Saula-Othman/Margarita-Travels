package tn.esprit.mrgarita.payment.controller;

import java.util.UUID;
import jakarta.validation.Valid;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import tn.esprit.mrgarita.payment.dto.*;
import tn.esprit.mrgarita.payment.entity.PaymentStatus;
import tn.esprit.mrgarita.payment.service.PaymentService;
import tn.esprit.mrgarita.payment.exception.ApiException;
import tn.esprit.mrgarita.payment.finance.*;
import java.math.BigDecimal;
import java.util.Map;

@RestController
@RequestMapping("/payments")
@RequiredArgsConstructor
public class PaymentController {
    private final PaymentService service;
    private final Checkout checkout;
    private final PaymentIdentity identity;
    private final HttpServletRequest request;

    private String authorization(){return request.getHeader("Authorization");}
    private String owner(){return identity.owner(authorization());}

    @PostMapping
    public ResponseEntity<PaymentResponse> pay(@Valid @RequestBody PaymentRequest payment) {
        var token=identity.token(authorization());
        String email=Boolean.TRUE.equals(token.getClaimAsBoolean("email_verified"))?token.getClaimAsString("email"):null;
        var response=checkout.pay(payment,identity.owner(token),email);
        return ResponseEntity.status(response.status()==PaymentStatus.FAILED?402:201).body(response);
    }

    @GetMapping("/{id}")
    public PaymentResponse get(@PathVariable Long id) {
        String owner=owner();
        var response=service.getPayment(id);
        if(!owner.equals(response.userId()))throw new ApiException(HttpStatus.NOT_FOUND,"Unknown payment");
        return response;
    }

    @GetMapping("/plans/{booking}")
    public Schedule.Summary plan(@PathVariable UUID booking){return checkout.summary(booking,owner());}

    @GetMapping("/wallet")
    public Map<String,BigDecimal> wallet(){return Map.of("balanceTnd",checkout.balance(owner()));}

    @GetMapping("/notifications")
    public java.util.List<Notice.Item> messages(){return checkout.messages(owner());}

    @GetMapping("/convert")
    public Map<String,Object> convert(@RequestParam BigDecimal amount,@RequestParam String currency){
        owner();
        return Map.of("converted",Rates.convert(amount,currency),"currency",currency,"demoRates",Rates.DEMO);
    }

    @GetMapping("/plans/{booking}/refund")
    public Checkout.Refund refundResult(@PathVariable UUID booking){return checkout.refundResult(booking,owner());}

    @PostMapping("/plans/{booking}/cancel")
    public Checkout.Refund cancel(@PathVariable UUID booking){
        identity.staff(authorization());
        return checkout.cancel(booking);
    }

    @PostMapping("/{id}/refund")
    public PaymentResponse refund(@PathVariable long id){
        identity.staff(authorization());
        return checkout.refundByPayment(id);
    }
}
