package tn.esprit.mrgarita.payment.finance;

import java.math.BigDecimal;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import tn.esprit.mrgarita.payment.dto.PaymentRequest;
import tn.esprit.mrgarita.payment.dto.PaymentResponse;

/** Payment of a booking: installments, promo code, wallet and refunds. */
public interface Checkout {

    ZoneId TUNIS = ZoneId.of("Africa/Tunis");

    record Refund(UUID bookingId, BigDecimal paidTnd, int percent, BigDecimal creditTnd) {}

    /** The payment plan of a booking. */
    Schedule.Summary summary(UUID id, String owner);

    /** Money available in the wallet, in TND. */
    BigDecimal balance(String owner);

    /** Pays the next installment. The promo code is used once, with the first one. */
    PaymentResponse pay(PaymentRequest req, String owner, String email);

    List<Notice.Item> messages(String owner);

    /** What was given back after a cancellation. */
    Refund refundResult(UUID booking, String owner);

    /** Booking cancelled the booking: gives back this percentage. */
    void onCancellation(UUID booking, String owner, int percent);

    /** Refund by an agent or an admin, always 100%. */
    Refund cancel(UUID booking);

    PaymentResponse refundByPayment(long id);
}
