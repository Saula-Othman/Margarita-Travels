package tn.esprit.mrgarita.payment.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "invoices")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Invoice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional = false)
    @JoinColumn(name = "payment_id", unique = true)
    private Payment payment;

    @Column(unique = true)
    private String invoiceNumber;

    @Column(nullable = false)
    private Instant issuedAt;
}
