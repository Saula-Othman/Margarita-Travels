package tn.esprit.mrgarita.payment.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.mrgarita.payment.entity.Payment;
import tn.esprit.mrgarita.payment.entity.PaymentStatus;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    org.springframework.data.domain.Slice<Payment> findByUserIdOrderByCreatedAtDescIdDesc(
            Long userId, org.springframework.data.domain.Pageable pageable);

    boolean existsByBookingIdAndStatus(Long bookingId, PaymentStatus status);
}
