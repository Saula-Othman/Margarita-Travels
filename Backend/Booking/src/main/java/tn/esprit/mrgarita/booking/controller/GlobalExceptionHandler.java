package tn.esprit.mrgarita.booking.controller;

import feign.FeignException;
import feign.RetryableException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import tn.esprit.mrgarita.booking.dto.ApiError;
import tn.esprit.mrgarita.booking.service.InvalidBookingStatusException;
import tn.esprit.mrgarita.booking.service.OfferUnavailableException;
import tn.esprit.mrgarita.booking.service.PolicyInUseException;
import tn.esprit.mrgarita.booking.service.ResourceNotFoundException;

import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiError> handleNotFound(ResourceNotFoundException ex, HttpServletRequest request) {
        return error(HttpStatus.NOT_FOUND, ex.getMessage(), request);
    }

    @ExceptionHandler({OfferUnavailableException.class, InvalidBookingStatusException.class,
            PolicyInUseException.class})
    public ResponseEntity<ApiError> handleConflict(RuntimeException ex, HttpServletRequest request) {
        return error(HttpStatus.CONFLICT, ex.getMessage(), request);
    }

    /** Every wrong field, for example "items[0].startDate: must be a date in the present or in the future". */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException ex, HttpServletRequest request) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(field -> field.getField() + ": " + field.getDefaultMessage())
                .sorted()
                .collect(Collectors.joining(", "));
        return error(HttpStatus.BAD_REQUEST, message, request);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> handleUnreadable(HttpServletRequest request) {
        return error(HttpStatus.BAD_REQUEST, "The request body is missing or is not valid JSON", request);
    }

    // RetryableException: no connection. FeignServerException: Cataloge answered 5xx, or no instance in Eureka
    @ExceptionHandler({RetryableException.class, FeignException.FeignServerException.class})
    public ResponseEntity<ApiError> handleCatalogeDown(HttpServletRequest request) {
        return error(HttpStatus.SERVICE_UNAVAILABLE, "Cataloge is not available, please try again later", request);
    }

    private static ResponseEntity<ApiError> error(HttpStatus status, String message, HttpServletRequest request) {
        return ResponseEntity.status(status).body(ApiError.of(status, message, request.getRequestURI()));
    }
}
