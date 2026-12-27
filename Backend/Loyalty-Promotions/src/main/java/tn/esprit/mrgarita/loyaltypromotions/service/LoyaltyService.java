package tn.esprit.mrgarita.loyaltypromotions.service;

import java.math.BigDecimal;
import tn.esprit.mrgarita.loyaltypromotions.dto.BookingCancelledData;
import tn.esprit.mrgarita.loyaltypromotions.dto.EventEnvelope;
import tn.esprit.mrgarita.loyaltypromotions.dto.LoyaltyAccountResponse;
import tn.esprit.mrgarita.loyaltypromotions.dto.PaymentDoneData;

public interface LoyaltyService {

    /** Balance of a user, 0 if nothing was paid yet. */
    LoyaltyAccountResponse getAccount(String userId);

    /** Points earned for a paid amount, rounded down. */
    long pointsFor(BigDecimal amount);

    /**
     * Credits the points of a payment.done event. The account is created on the
     * first payment. Returns the points added, or 0 when the event was already
     * handled, is not valid or earns nothing.
     */
    long handlePaymentDone(EventEnvelope<PaymentDoneData> event);

    /**
     * Takes back the points of a cancelled booking, in proportion to the refund.
     * Returns the points removed.
     */
    long handleBookingCancelled(EventEnvelope<BookingCancelledData> event);
}
