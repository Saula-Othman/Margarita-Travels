package tn.esprit.mrgarita.loyaltypromotions.exception;

/** Mapped to 410 (expired promo code). */
public class GoneException extends RuntimeException {
    public GoneException(String message) {
        super(message);
    }
}
