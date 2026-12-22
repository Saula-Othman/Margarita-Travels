package tn.esprit.mrgarita.booking.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.mrgarita.booking.dto.CancellationPolicyRequest;
import tn.esprit.mrgarita.booking.dto.CancellationPolicyResponse;
import tn.esprit.mrgarita.booking.entity.CancellationPolicy;
import tn.esprit.mrgarita.booking.repository.CancellationPolicyRepository;

import java.util.List;

@Service
@Transactional
public class CancellationPolicyService {

    private final CancellationPolicyRepository cancellationPolicyRepository;

    public CancellationPolicyService(CancellationPolicyRepository cancellationPolicyRepository) {
        this.cancellationPolicyRepository = cancellationPolicyRepository;
    }

    public CancellationPolicyResponse create(CancellationPolicyRequest request) {
        CancellationPolicy policy = CancellationPolicy.builder()
                .deadlineHours(request.deadlineHours())
                .refundPercent(request.refundPercent())
                .build();
        return toResponse(cancellationPolicyRepository.save(policy));
    }

    @Transactional(readOnly = true)
    public CancellationPolicyResponse get(String id) {
        return toResponse(findEntity(id));
    }

    @Transactional(readOnly = true)
    public List<CancellationPolicyResponse> list() {
        return cancellationPolicyRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    CancellationPolicy findEntity(String id) {
        return cancellationPolicyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Cancellation policy not found: " + id));
    }

    private CancellationPolicyResponse toResponse(CancellationPolicy policy) {
        return new CancellationPolicyResponse(
                policy.getId(),
                policy.getDeadlineHours(),
                policy.getRefundPercent()
        );
    }
}
