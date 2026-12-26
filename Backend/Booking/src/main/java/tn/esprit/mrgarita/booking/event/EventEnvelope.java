package tn.esprit.mrgarita.booking.event;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/** Message format of all the events (see Documentation/API-Contracts.md, section 4). */
public record EventEnvelope(
        String eventId,
        String type,
        Instant occurredAt,
        Map<String, Object> data
) {

    public static EventEnvelope of(String type, Map<String, Object> data) {
        return new EventEnvelope(UUID.randomUUID().toString(), type, Instant.now(), data);
    }
}
