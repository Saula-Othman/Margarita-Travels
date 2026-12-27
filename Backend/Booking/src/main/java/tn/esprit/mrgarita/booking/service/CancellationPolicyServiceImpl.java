package tn.esprit.mrgarita.booking.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.mrgarita.booking.dto.CancellationPolicyRequest;
import tn.esprit.mrgarita.booking.dto.CancellationPolicyResponse;
import tn.esprit.mrgarita.booking.entity.CancellationPolicy;
import tn.esprit.mrgarita.booking.repository.BookingRepository;
import tn.esprit.mrgarita.booking.repository.CancellationPolicyRepository;

import java.util.List;

@Service
@Transactional
public class CancellationPolicyServiceImpl implements CancellationPolicyService {

    private final CancellationPolicyRepository cancellationPolicyRepository;
    private final BookingRepository bookingRepository;

    public CancellationPolicyServiceImpl(CancellationPolicyRepository cancellationPolicyRepository,
                                     BookingRepository bookingRepository) {
        this.cancellationPolicyRepository = cancellationPolicyRepository;
        this.bookingRepository = bookingRepository;
    }

    @Override
    public CancellationPolicyResponse create(CancellationPolicyRequest request) {
        CancellationPolicy policy = CancellationPolicy.builder()
                .deadlineHours(request.deadlineHours())
                .refundPercent(request.refundPercent())
                .build();
        return toResponse(cancellationPolicyRepository.save(policy));
    }

    @Override
    @Transactional(readOnly = true)
    public CancellationPolicyResponse get(String id) {
        return toResponse(findEntity(id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<CancellationPolicyResponse> list() {
        return cancellationPolicyRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    public CancellationPolicyResponse update(String id, CancellationPolicyRequest request) {
        CancellationPolicy policy = findEntity(id);
        checkNotUsed(id);
        policy.setDeadlineHours(request.deadlineHours());
        policy.setRefundPercent(request.refundPercent());
        return toResponse(cancellationPolicyRepository.save(policy));
    }

    @Override
    public void delete(String id) {
        CancellationPolicy policy = findEntity(id);
        checkNotUsed(id);
        cancellationPolicyRepository.delete(policy);
    }

    private void checkNotUsed(String id) {
        if (bookingRepository.existsByCancellationPolicyId(id)) {
            throw new PolicyInUseException("Cancellation policy " + id + " is used by at least one booking");
        }
    }

    @Override
    public CancellationPolicy findEntity(String id) {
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
