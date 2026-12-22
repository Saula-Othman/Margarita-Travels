package tn.esprit.mrgarita.payment.exception;

import org.springframework.http.HttpStatus;

import java.time.Instant;

/** Error format shared by all services (API contract, section 1). */
public record ErrorResponse(Instant timestamp, int status, String error, String message, String path) {

    public static ErrorResponse of(HttpStatus status, String message, String path) {
        return new ErrorResponse(Instant.now(), status.value(), status.getReasonPhrase(), message, path);
    }
}
