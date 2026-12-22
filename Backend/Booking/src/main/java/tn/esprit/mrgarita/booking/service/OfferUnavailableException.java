package tn.esprit.mrgarita.booking.service;

public class OfferUnavailableException extends RuntimeException {

    public OfferUnavailableException(String message) {
        super(message);
    }
}
