package tn.esprit.mrgarita.payment.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.mrgarita.payment.dto.PaymentRequest;
import tn.esprit.mrgarita.payment.dto.PaymentResponse;
import tn.esprit.mrgarita.payment.entity.PaymentStatus;
import tn.esprit.mrgarita.payment.service.PaymentService;

/** Through the gateway: /payment/payments (service id in lowercase). */
@RestController
@RequestMapping("/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService service;

    /** 201 when paid, 402 when the payment is declined. */
    @PostMapping
    public ResponseEntity<PaymentResponse> pay(@Valid @RequestBody PaymentRequest request) {
        PaymentResponse response = service.pay(request);
        HttpStatus status = response.status() == PaymentStatus.FAILED
                ? HttpStatus.PAYMENT_REQUIRED : HttpStatus.CREATED;
        return ResponseEntity.status(status).body(response);
    }

    @GetMapping("/{id}")
    public PaymentResponse get(@PathVariable Long id) {
        return service.getPayment(id);
    }

    @PostMapping("/{id}/refund")
    public PaymentResponse refund(@PathVariable Long id) {
        return service.refund(id);
    }
}
