package tn.esprit.mrgarita.payment.repository;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.mrgarita.payment.entity.Payment;
import tn.esprit.mrgarita.payment.entity.PaymentStatus;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    org.springframework.data.domain.Slice<Payment> findByUserIdOrderByCreatedAtDescIdDesc(
            String userId, org.springframework.data.domain.Pageable pageable);

    java.util.List<Payment> findByBookingIdAndStatusOrderByIdAsc(UUID bookingId, PaymentStatus status);
    java.util.List<Payment> findByCreatedAtGreaterThanEqualAndCreatedAtLessThanOrRefundedAtGreaterThanEqualAndRefundedAtLessThan(
            java.time.Instant start, java.time.Instant end, java.time.Instant refundStart, java.time.Instant refundEnd);
    boolean existsByBookingIdAndStatus(UUID bookingId, PaymentStatus status);
}
