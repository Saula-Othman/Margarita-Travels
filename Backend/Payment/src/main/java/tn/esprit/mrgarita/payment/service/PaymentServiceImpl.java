package tn.esprit.mrgarita.payment.service;

import java.util.UUID;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import tn.esprit.mrgarita.payment.event.PaymentOutbox;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.mrgarita.payment.client.BookingClient;
import tn.esprit.mrgarita.payment.client.LoyaltyClient;
import tn.esprit.mrgarita.payment.config.RabbitConfig;
import tn.esprit.mrgarita.payment.dto.BookingDto;
import tn.esprit.mrgarita.payment.dto.InvoiceResponse;
import tn.esprit.mrgarita.payment.dto.PaymentRequest;
import tn.esprit.mrgarita.payment.dto.PaymentResponse;
import tn.esprit.mrgarita.payment.dto.PromoDto;
import tn.esprit.mrgarita.payment.entity.Invoice;
import tn.esprit.mrgarita.payment.entity.Payment;
import tn.esprit.mrgarita.payment.entity.PaymentMethod;
import tn.esprit.mrgarita.payment.entity.PaymentStatus;
import tn.esprit.mrgarita.payment.event.EventEnvelope;
import tn.esprit.mrgarita.payment.exception.ApiException;
import tn.esprit.mrgarita.payment.repository.InvoiceRepository;
import tn.esprit.mrgarita.payment.repository.PaymentRepository;

import java.time.Instant;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentServiceImpl implements PaymentService {

    private final PaymentRepository paymentRepository;
    private final InvoiceRepository invoiceRepository;
    private final BookingClient bookingClient;
    private final LoyaltyClient loyaltyClient;

    @org.springframework.beans.factory.annotation.Value("${payment.legacy-booking:false}")
    private boolean legacyBooking;
    private final PaymentOutbox outbox;

    @Override
    public BookingDto checkedBooking(PaymentRequest req) {
        if (req.method() == PaymentMethod.CARD
                && (req.cardNumber() == null || !req.cardNumber().matches("[0-9]{12,19}"))) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Simulation requires 12 to 19 card digits");
        }
        BookingDto booking = fetchBooking(req.bookingId());

        if ("CANCELLED".equalsIgnoreCase(booking.status())) {
            throw new ApiException(HttpStatus.CONFLICT, "Booking " + booking.id() + " is cancelled");
        }
        if(!req.bookingId().equals(booking.id()) || booking.totalPrice().signum()<=0 ||
                booking.totalPrice().stripTrailingZeros().scale()>2 || booking.status()==null)
            throw new ApiException(HttpStatus.BAD_GATEWAY,"Invalid Booking data");
        return booking;
    }

    @Override
    public PromoDto checkedPromo(String code) {
        try {
            PromoDto promo = loyaltyClient.validate(new PromoDto.Check(code));
            if (promo == null || !promo.valid() || promo.code() == null || promo.discountPct() == null
                    || promo.discountPct() < 1 || promo.discountPct() > 100) {
                throw new ApiException(HttpStatus.BAD_GATEWAY, "Invalid answer from Loyalty");
            }
            return promo;
        } catch (FeignException.NotFound | FeignException.BadRequest e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "This promo code does not exist");
        } catch (FeignException.Gone e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "This promo code has expired");
        } catch (FeignException e) {
            // never charge the full price in silence: the client chooses
            log.warn("Loyalty call failed: {}", e.getMessage());
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "The promo code cannot be checked now. Try again later or pay without it");
        }
    }

    @Override
    public PaymentResponse record(PaymentRequest req,BookingDto booking,java.math.BigDecimal amount,
                                  java.math.BigDecimal total,String promoCode,Integer discountPct,
                                  boolean declined,String reference,int index,int parts,String currency) {
        Payment payment = Payment.builder()
                .bookingId(booking.id())
                .userId(booking.userId())
                .amount(amount).currency(currency).installmentNumber(index).installments(parts)
                .convertedAmount(tn.esprit.mrgarita.payment.finance.Rates.convert(amount,currency))
                .method(req.method())
                .status(PaymentStatus.PENDING)
                .transactionRef(reference)
                .promoCode(promoCode).discountPct(discountPct)
                .build();

        if (declined) {
            payment.setStatus(PaymentStatus.FAILED);
            payment.setFailureReason("Card declined");
        } else {
            payment.setStatus(PaymentStatus.COMPLETED);
        }
        payment = paymentRepository.save(payment);

        if (payment.getStatus() == PaymentStatus.COMPLETED) {
            payment.setInvoice(createInvoice(payment));
            if(index==parts) publish(RabbitConfig.PAYMENT_DONE, Map.of(
                    "paymentId", payment.getId(),
                    "bookingId", payment.getBookingId().toString(),
                    "userId", payment.getUserId(),
                    "amount", total));
        } else {
            publish(RabbitConfig.PAYMENT_FAILED, Map.of(
                    "paymentId", payment.getId(),
                    "bookingId", payment.getBookingId().toString(),
                    "reason", payment.getFailureReason()));
        }
        return PaymentResponse.from(payment);
    }

    @Override
    @Transactional(readOnly = true)
    public org.springframework.data.domain.Slice<PaymentResponse> history(String userId, int page, int size) {
        if (page < 0 || size < 1 || size > 50 || (long) page * size > Integer.MAX_VALUE) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid page or size (1-50)");
        }
        return paymentRepository.findByUserIdOrderByCreatedAtDescIdDesc(userId,
                org.springframework.data.domain.PageRequest.of(page, size)).map(PaymentResponse::from);
    }

    @Override
    @Transactional(readOnly = true)
    public PaymentResponse getPayment(Long id) {
        return PaymentResponse.from(findPayment(id));
    }

    @Override
    @Transactional(readOnly = true)
    public InvoiceResponse getInvoice(Long id, String owner) {
        return invoiceRepository.findById(id)
                .filter(invoice -> owner.equals(invoice.getPayment().getUserId()))
                .map(InvoiceResponse::from)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Invoice " + id + " not found"));
    }

    // ---------------------------------------------------------------- helpers

    private BookingDto fetchBooking(UUID bookingId) {
        try {
            BookingDto booking;
            if (legacyBooking) {
                var response = bookingClient.getLegacyBooking(bookingId);
                booking = response == null ? null : response.toBooking();
            } else {
                booking = bookingClient.getBooking(bookingId);
            }
            if (booking == null || booking.totalPrice() == null || booking.userId() == null || booking.userId().isBlank()) {
                throw new ApiException(HttpStatus.BAD_GATEWAY, "Invalid answer from Booking");
            }
            return booking;
        } catch (FeignException.NotFound e) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Booking " + bookingId + " not found");
        } catch (FeignException e) {
            log.warn("Booking call failed: {}", e.getMessage());
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Booking service is unavailable");
        }
    }

    private Invoice createInvoice(Payment payment) {
        Invoice invoice = Invoice.builder()
                .payment(payment)
                .invoiceNumber("INV-" + Instant.now().getEpochSecond() + "-" + payment.getId())
                .issuedAt(Instant.now())
                .build();
        return invoiceRepository.save(invoice);
    }

    private Payment findPayment(Long id) {
        return paymentRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Payment " + id + " not found"));
    }

    @Override
    public void recordRefund(UUID bookingId, String userId, int percent) {
        publish(RabbitConfig.PAYMENT_REFUNDED, Map.of(
                "bookingId", bookingId.toString(),
                "userId", userId,
                "refundPercent", percent));
    }

    private void publish(String routingKey, Map<String, Object> data) {
        outbox.enqueue(EventEnvelope.of(routingKey, data));
    }
}
