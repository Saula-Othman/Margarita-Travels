package tn.esprit.mrgarita.payment.controller;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import tn.esprit.mrgarita.payment.dto.PaymentResponse;
import tn.esprit.mrgarita.payment.service.PaymentService;

@RestController
@RequiredArgsConstructor
public class HistoryController {
    private final PaymentIdentity identity;
    private final PaymentService service;

    public record History(List<PaymentResponse> items, int page, boolean hasNext) {}

    @GetMapping("/payments/me")
    public History history(@RequestHeader(value = "Authorization", required = false) String header,
                           @RequestParam(defaultValue = "0") int page,
                           @RequestParam(defaultValue = "20") int size) {
        String owner = identity.owner(header);
        var result = service.history(owner, page, size);
        return new History(result.getContent(), page, result.hasNext());
    }
}
