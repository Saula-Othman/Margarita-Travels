package tn.esprit.mrgarita.payment.service;

import feign.FeignException;
import feign.Request;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tn.esprit.mrgarita.payment.event.PaymentOutbox;
import org.springframework.http.HttpStatus;
import tn.esprit.mrgarita.payment.client.BookingClient;
import tn.esprit.mrgarita.payment.config.RabbitConfig;
import tn.esprit.mrgarita.payment.dto.BookingDto;
import tn.esprit.mrgarita.payment.dto.PaymentRequest;
import tn.esprit.mrgarita.payment.dto.PaymentResponse;
import tn.esprit.mrgarita.payment.entity.Invoice;
import tn.esprit.mrgarita.payment.entity.Payment;
import tn.esprit.mrgarita.payment.entity.PaymentMethod;
import tn.esprit.mrgarita.payment.entity.PaymentStatus;
import tn.esprit.mrgarita.payment.exception.ApiException;
import tn.esprit.mrgarita.payment.repository.InvoiceRepository;
import tn.esprit.mrgarita.payment.repository.PaymentRepository;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {
    private static final java.util.UUID BOOKING = java.util.UUID.fromString("e6ec599a-693a-423c-b52d-5d29f5d645b5");
    private static final String SUBJECT = "34b351aa-7142-4f04-9788-184a2fe4cc04";

    @Mock PaymentRepository paymentRepository;
    @Mock InvoiceRepository invoiceRepository;
    @Mock BookingClient bookingClient;
    @Mock PaymentOutbox outbox;

    PaymentService service;
    tn.esprit.mrgarita.payment.finance.Checkout checkout;

    private PaymentResponse pay(PaymentRequest request) {
        return checkout.pay(request,SUBJECT,null);
    }

    @BeforeEach
    void setUp() {
        service = new PaymentServiceImpl(paymentRepository, invoiceRepository, bookingClient,
                mock(tn.esprit.mrgarita.payment.client.LoyaltyClient.class), outbox);
        checkout = new tn.esprit.mrgarita.payment.finance.CheckoutImpl(
                mock(tn.esprit.mrgarita.payment.finance.Schedules.class),
                mock(tn.esprit.mrgarita.payment.finance.Notices.class),
                service, paymentRepository, mock(tn.esprit.mrgarita.payment.finance.TestStripe.class),
                mock(jakarta.persistence.EntityManager.class));
    }

    private void stubSaves() {
        when(paymentRepository.save(any(Payment.class))).thenAnswer(inv -> {
            Payment p = inv.getArgument(0);
            if (p.getId() == null) p.setId(1L);
            return p;
        });
    }

    @Test
    void pay_success_createsInvoiceAndPublishesPaymentDone() {
        when(bookingClient.getBooking(BOOKING)).thenReturn(new BookingDto(BOOKING, SUBJECT, new BigDecimal("350.00"), "CREATED"));
        when(paymentRepository.existsByBookingIdAndStatus(BOOKING, PaymentStatus.COMPLETED)).thenReturn(false);
        when(invoiceRepository.save(any(Invoice.class))).thenAnswer(inv -> {
            Invoice i = inv.getArgument(0);
            i.setId(9L);
            return i;
        });
        stubSaves();

        PaymentResponse res = pay(new PaymentRequest(BOOKING, PaymentMethod.CARD, "4242424242424242"));

        assertEquals(PaymentStatus.COMPLETED, res.status());
        assertEquals(SUBJECT, res.userId());
        assertEquals(new BigDecimal("350.00"), res.amount());
        assertEquals(9L, res.invoiceId());
        var event = org.mockito.ArgumentCaptor.forClass(tn.esprit.mrgarita.payment.event.EventEnvelope.class);
        verify(outbox).enqueue(event.capture());
        assertEquals("payment.done",event.getValue().type());
        assertEquals(BOOKING.toString(), event.getValue().data().get("bookingId"));
        assertEquals(SUBJECT, event.getValue().data().get("userId"));
    }

    @Test
    void pay_declinedCard_savesFailedAndPublishesPaymentFailed() {
        when(bookingClient.getBooking(BOOKING)).thenReturn(new BookingDto(BOOKING, SUBJECT, new BigDecimal("350.00"), "CREATED"));
        when(paymentRepository.existsByBookingIdAndStatus(BOOKING, PaymentStatus.COMPLETED)).thenReturn(false);
        stubSaves();

        PaymentResponse res = pay(new PaymentRequest(BOOKING, PaymentMethod.CARD, "4000000000000000"));

        assertEquals(PaymentStatus.FAILED, res.status());
        assertNull(res.invoiceId());
        verify(invoiceRepository, never()).save(any());
        var event = org.mockito.ArgumentCaptor.forClass(tn.esprit.mrgarita.payment.event.EventEnvelope.class);
        verify(outbox).enqueue(event.capture());
        assertEquals("payment.failed",event.getValue().type());
        assertEquals(BOOKING.toString(), event.getValue().data().get("bookingId"));
    }

    @Test
    void pay_alreadyPaid_throwsConflict() {
        when(bookingClient.getBooking(BOOKING)).thenReturn(new BookingDto(BOOKING, SUBJECT, new BigDecimal("350.00"), "CREATED"));
        when(paymentRepository.existsByBookingIdAndStatus(BOOKING, PaymentStatus.COMPLETED)).thenReturn(true);

        ApiException e = assertThrows(ApiException.class,
                () -> pay(new PaymentRequest(BOOKING, PaymentMethod.CARD, "4242424242424242")));
        assertEquals(HttpStatus.CONFLICT, e.getStatus());
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void pay_cancelledBooking_throwsConflict() {
        when(bookingClient.getBooking(BOOKING)).thenReturn(new BookingDto(BOOKING, SUBJECT, new BigDecimal("350.00"), "CANCELLED"));

        ApiException e = assertThrows(ApiException.class,
                () -> pay(new PaymentRequest(BOOKING, PaymentMethod.CASH, null)));
        assertEquals(HttpStatus.CONFLICT, e.getStatus());
    }

    @Test
    void pay_bookingNotFound_throws404() {
        Request request = Request.create(Request.HttpMethod.GET, "/bookings/" + BOOKING,
                Collections.emptyMap(), null, StandardCharsets.UTF_8, null);
        when(bookingClient.getBooking(BOOKING))
                .thenThrow(new FeignException.NotFound("not found", request, null, Collections.emptyMap()));

        ApiException e = assertThrows(ApiException.class,
                () -> pay(new PaymentRequest(BOOKING, PaymentMethod.CASH, null)));
        assertEquals(HttpStatus.NOT_FOUND, e.getStatus());
    }

    @Test
    void refund_completedPayment_becomesRefunded() {
        Payment p = Payment.builder().id(1L).bookingId(BOOKING).userId(SUBJECT)
                .amount(new BigDecimal("350.00")).status(PaymentStatus.COMPLETED).build();
        when(paymentRepository.findById(1L)).thenReturn(Optional.of(p));
        when(paymentRepository.lockCompleted(BOOKING, PaymentStatus.COMPLETED)).thenReturn(java.util.List.of(p));

        PaymentResponse res = checkout.refundByPayment(1L);

        assertEquals(PaymentStatus.REFUNDED, res.status());
        assertNotNull(res.refundedAt());
    }

    @Test
    void refund_failedPayment_throwsConflict() {
        Payment p = Payment.builder().id(1L).status(PaymentStatus.FAILED).build();
        when(paymentRepository.findById(1L)).thenReturn(Optional.of(p));

        ApiException e = assertThrows(ApiException.class, () -> checkout.refundByPayment(1L));
        assertEquals(HttpStatus.CONFLICT, e.getStatus());
    }

    @Test
    void refund_unknownPayment_throws404() {
        when(paymentRepository.findById(99L)).thenReturn(Optional.empty());

        ApiException e = assertThrows(ApiException.class, () -> checkout.refundByPayment(99L));
        assertEquals(HttpStatus.NOT_FOUND, e.getStatus());
    }
}
