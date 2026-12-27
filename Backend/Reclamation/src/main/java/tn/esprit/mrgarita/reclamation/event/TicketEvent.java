package tn.esprit.mrgarita.reclamation.event;

import java.time.Instant;
import java.util.UUID;

public record TicketEvent(UUID eventId, String type, Instant occurredAt, Data data) {
    public record Data(long ticketId, String bookingId) {
    }

    public static TicketEvent creer(String type, long id, String bookingId) {
        return new TicketEvent(UUID.randomUUID(), type, Instant.now(), new Data(id, bookingId));
    }
}
