package tn.esprit.mrgarita.booking.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.esprit.mrgarita.booking.dto.CancellationPolicyRequest;
import tn.esprit.mrgarita.booking.dto.CancellationPolicyResponse;
import tn.esprit.mrgarita.booking.service.CancellationPolicyService;

import java.util.List;

@RestController
@RequestMapping("/api/cancellation-policies")
public class CancellationPolicyController {

    private final CancellationPolicyService cancellationPolicyService;

    public CancellationPolicyController(CancellationPolicyService cancellationPolicyService) {
        this.cancellationPolicyService = cancellationPolicyService;
    }

    @PostMapping
    public ResponseEntity<CancellationPolicyResponse> create(@Valid @RequestBody CancellationPolicyRequest request) {
        CancellationPolicyResponse response = cancellationPolicyService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{id}")
    public CancellationPolicyResponse get(@PathVariable String id) {
        return cancellationPolicyService.get(id);
    }

    @GetMapping
    public List<CancellationPolicyResponse> list() {
        return cancellationPolicyService.list();
    }

    @PutMapping("/{id}")
    public CancellationPolicyResponse update(@PathVariable String id,
                                             @Valid @RequestBody CancellationPolicyRequest request) {
        return cancellationPolicyService.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        cancellationPolicyService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
