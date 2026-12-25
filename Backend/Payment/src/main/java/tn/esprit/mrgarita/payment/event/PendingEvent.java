package tn.esprit.mrgarita.payment.event;

import jakarta.persistence.*;

@Entity
@Table(name="payment_outbox")
public class PendingEvent {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    Long id;
    @Column(nullable=false, length=4096)
    String payload;
    java.time.Instant lastAttempt;
}
