package tn.esprit.mrgarita.reviews.exception;

import java.time.Instant;

/** Error format shared by all services (see Documentation/API-Contracts.md). */
public record ApiError(Instant timestamp, int status, String error, String message, String path) {
}
