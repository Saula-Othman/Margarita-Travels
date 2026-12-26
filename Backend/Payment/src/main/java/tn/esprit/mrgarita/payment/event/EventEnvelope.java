package tn.esprit.mrgarita.payment.event;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/** Message format defined in the API contract (section 4). */
public record EventEnvelope(String eventId, String type, Instant occurredAt, Map<String, Object> data) {

    public static EventEnvelope of(String type, Map<String, Object> data) {
        return new EventEnvelope(UUID.randomUUID().toString(), type, Instant.now(), data);
    }
}
