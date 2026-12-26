package tn.esprit.mrgarita.loyaltypromotions.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * Message format shared by all RabbitMQ events:
 * {"eventId": "...", "type": "payment.done", "occurredAt": "...", "data": {...}}
 */
public record EventEnvelope<T>(String eventId, String type, Instant occurredAt, T data) {

    public static <T> EventEnvelope<T> of(String type, T data) {
        return new EventEnvelope<>(UUID.randomUUID().toString(), type, Instant.now(), data);
    }
}
