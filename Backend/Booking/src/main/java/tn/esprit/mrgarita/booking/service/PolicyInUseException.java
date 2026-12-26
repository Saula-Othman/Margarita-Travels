package tn.esprit.mrgarita.booking.service;

public class PolicyInUseException extends RuntimeException {

    public PolicyInUseException(String message) {
        super(message);
    }
}
