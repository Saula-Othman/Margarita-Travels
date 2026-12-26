package tn.esprit.mrgarita.loyaltypromotions.dto;

import java.time.Instant;

/** Error format shared by all services (see Documentation/API-Contracts.md). */
public record ErrorResponse(Instant timestamp, int status, String error, String message, String path) {
}
