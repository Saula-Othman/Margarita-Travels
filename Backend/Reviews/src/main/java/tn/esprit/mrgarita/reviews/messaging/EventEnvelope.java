package tn.esprit.mrgarita.reviews.messaging;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/** Message format of the API contract (section 4): {eventId, type, occurredAt, data}. */
public record EventEnvelope(String eventId, String type, Instant occurredAt, Map<String, Object> data) {

    public static EventEnvelope of(String type, Map<String, Object> data) {
        return new EventEnvelope(UUID.randomUUID().toString(), type, Instant.now(), data);
    }
}
