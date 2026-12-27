package tn.esprit.mrgarita.payment.service;

import java.math.BigDecimal;
import java.util.UUID;
import org.springframework.data.domain.Slice;
import tn.esprit.mrgarita.payment.dto.BookingDto;
import tn.esprit.mrgarita.payment.dto.InvoiceResponse;
import tn.esprit.mrgarita.payment.dto.PaymentRequest;
import tn.esprit.mrgarita.payment.dto.PaymentResponse;
import tn.esprit.mrgarita.payment.dto.PromoDto;

public interface PaymentService {

    /** Reads the booking in Booking and checks that it can be paid. */
    BookingDto checkedBooking(PaymentRequest req);

    /** Asks Loyalty for the discount. 400 if the code is unknown or expired, 503 if Loyalty does not answer. */
    PromoDto checkedPromo(String code);

    /**
     * Saves one installment, its invoice and the event for the other services.
     * amount: this installment. total: the whole booking after the discount, sent in payment.done.
     */
    PaymentResponse record(PaymentRequest req, BookingDto booking, BigDecimal amount,
                           BigDecimal total, String promoCode, Integer discountPct,
                           boolean declined, String reference, int index, int parts, String currency);

    Slice<PaymentResponse> history(String userId, int page, int size);

    PaymentResponse getPayment(Long id);

    InvoiceResponse getInvoice(Long id, String owner);

    /** Publishes payment.refunded. Loyalty takes back the points in proportion to the percentage. */
    void recordRefund(UUID bookingId, String userId, int percent);
}
