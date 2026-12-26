package tn.esprit.mrgarita.payment.finance;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name="payment_notices")
public class Notice {
    @Id String noticeId;
    String userId;
    Long invoiceId;
    String recipient, message;
    Instant createdAt, sentAt;
    int attempts;

    public record Item(String message, Instant createdAt, Instant sentAt, Long invoiceId) {}
    Item item() { return new Item(message,createdAt,sentAt,invoiceId); }
}
