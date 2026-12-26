package tn.esprit.mrgarita.payment.entity;

import java.util.UUID;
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
    @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.VARCHAR)
    @Column(length = 36, nullable = false)
    private UUID bookingId;

    /** Copied from Booking so Loyalty can credit points. */
    @Column(nullable = false)
    private String userId;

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
    /** Null when no promo code was used. The amount already contains the discount. */
    private String promoCode;
    private Integer discountPct;

    private Instant refundedAt;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @OneToOne(mappedBy = "payment", cascade = CascadeType.ALL)
    private Invoice invoice;

    @PrePersist
    void onCreate() { createdAt = Instant.now(); }
}
