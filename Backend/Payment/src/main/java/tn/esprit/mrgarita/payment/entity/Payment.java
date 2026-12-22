package tn.esprit.mrgarita.payment.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "payments")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Reference to Booking (no foreign key across services). */
    @Column(nullable = false)
    private Long bookingId;

    /** Copied from Booking so Loyalty can credit points. */
    @Column(nullable = false)
    private Long userId;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentMethod method;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentStatus status;

    @Column(unique = true)
    private String transactionRef;

    private String failureReason;
    private Integer installmentNumber;
    private Integer installments;
    private String currency;
    private BigDecimal convertedAmount;
    private BigDecimal refundAmount;

    private Instant refundedAt;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @OneToOne(mappedBy = "payment", cascade = CascadeType.ALL)
    private Invoice invoice;

    @PrePersist
    void onCreate() { createdAt = Instant.now(); }
}
