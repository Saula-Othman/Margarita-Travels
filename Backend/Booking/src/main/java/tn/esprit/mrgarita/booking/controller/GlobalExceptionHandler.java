package tn.esprit.mrgarita.booking.controller;

import feign.FeignException;
import feign.RetryableException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import tn.esprit.mrgarita.booking.service.InvalidBookingStatusException;
import tn.esprit.mrgarita.booking.service.OfferUnavailableException;
import tn.esprit.mrgarita.booking.service.PolicyInUseException;
import tn.esprit.mrgarita.booking.service.ResourceNotFoundException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public ProblemDetail handleNotFound(ResourceNotFoundException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(OfferUnavailableException.class)
    public ProblemDetail handleOfferUnavailable(OfferUnavailableException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(InvalidBookingStatusException.class)
    public ProblemDetail handleInvalidStatus(InvalidBookingStatusException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(PolicyInUseException.class)
    public ProblemDetail handlePolicyInUse(PolicyInUseException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
    }

    // RetryableException: no connection. FeignServerException: Cataloge answered 5xx, or no instance in Eureka
    @ExceptionHandler({RetryableException.class, FeignException.FeignServerException.class})
    public ProblemDetail handleCatalogeDown(FeignException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE,
                "Cataloge is not available, please try again later");
    }
}
