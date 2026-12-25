package tn.esprit.mrgarita.payment.repository;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.mrgarita.payment.entity.Payment;
import tn.esprit.mrgarita.payment.entity.PaymentStatus;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    org.springframework.data.domain.Slice<Payment> findByUserIdOrderByCreatedAtDescIdDesc(
            String userId, org.springframework.data.domain.Pageable pageable);

    java.util.List<Payment> findByCreatedAtGreaterThanEqualAndCreatedAtLessThanOrRefundedAtGreaterThanEqualAndRefundedAtLessThan(
            java.time.Instant start, java.time.Instant end, java.time.Instant refundStart, java.time.Instant refundEnd);
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select p from Payment p where p.bookingId = ?1 and p.status = ?2 order by p.id")
    java.util.List<Payment> lockCompleted(UUID booking, PaymentStatus status);

    boolean existsByBookingIdAndStatus(UUID bookingId, PaymentStatus status);
}
