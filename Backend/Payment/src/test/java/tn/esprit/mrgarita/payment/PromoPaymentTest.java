package tn.esprit.mrgarita.payment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.sun.net.httpserver.HttpServer;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.*;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import tn.esprit.mrgarita.payment.client.BookingClient;
import tn.esprit.mrgarita.payment.dto.*;
import tn.esprit.mrgarita.payment.entity.*;
import tn.esprit.mrgarita.payment.event.EventEnvelope;
import tn.esprit.mrgarita.payment.event.PaymentOutbox;
import tn.esprit.mrgarita.payment.exception.ApiException;
import tn.esprit.mrgarita.payment.finance.Checkout;

/** Promo codes: a small HTTP server answers like Loyalty, so the Feign call is real. */
@SpringBootTest
class PromoPaymentTest {

    private static HttpServer loyalty;
    private static final AtomicReference<String> received = new AtomicReference<>();

    @MockitoBean BookingClient booking;
    @MockitoBean RabbitTemplate rabbit;
    @MockitoBean JwtDecoder decoder;
    @MockitoBean PaymentOutbox outbox;
    @Autowired Checkout checkout;

    private final UUID id = UUID.randomUUID();
    private final String user = UUID.randomUUID().toString();

    @DynamicPropertySource
    static void loyalty(DynamicPropertyRegistry registry) throws Exception {
        loyalty = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        loyalty.createContext("/promos/validate", exchange -> {
            String body = new String(exchange.getRequestBody().readAllBytes());
            received.set(body);
            int status = body.contains("OLD") ? 410 : body.contains("NOPE") ? 404 : body.contains("DOWN") ? 500 : 200;
            int percent = body.toUpperCase().contains("FREE") ? 100 : 10;
            byte[] answer = (status == 200
                    ? "{\"code\":\"" + (percent == 100 ? "FREE" : "SEA10") + "\",\"valid\":true,\"active\":true,\"discountPct\":"
                            + percent + ",\"expiresAt\":\"2030-01-01T00:00:00Z\"}"
                    : "{\"status\":" + status + "}").getBytes();
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, answer.length);
            exchange.getResponseBody().write(answer);
            exchange.close();
        });
        loyalty.start();
        registry.add("payment.loyalty-url", () -> "http://localhost:" + loyalty.getAddress().getPort());
    }

    @AfterAll
    static void stop() {
        loyalty.stop(0);
    }

    @BeforeEach
    void setUp() {
        received.set(null);
        when(booking.getBooking(id)).thenReturn(
                new BookingDto(id, user, new BigDecimal("1000.00"), "PENDING", LocalDate.now().plusDays(200)));
    }

    private PaymentResponse pay(String code, int parts, int index) {
        return pay(code, parts, index, "4242424242424242");
    }

    private PaymentResponse pay(String code, int parts, int index, String card) {
        return checkout.pay(new PaymentRequest(id, PaymentMethod.CARD, card, parts, index, "TND", code), user, null);
    }

    private EventEnvelope lastEvent() {
        var captor = org.mockito.ArgumentCaptor.forClass(EventEnvelope.class);
        verify(outbox, atLeastOnce()).enqueue(captor.capture());
        List<EventEnvelope> all = captor.getAllValues();
        return all.get(all.size() - 1);
    }

    @Test
    void discountIsAppliedAndSentToLoyalty() {
        PaymentResponse paid = pay(" sea10 ", 1, 1);

        assertThat(received.get()).isEqualTo("{\"code\":\"sea10\"}");
        assertThat(paid.amount()).isEqualByComparingTo("900");
        assertThat(paid.promoCode()).isEqualTo("SEA10");
        assertThat(paid.discountPct()).isEqualTo(10);
        assertThat(lastEvent().type()).isEqualTo("payment.done");
        assertThat((BigDecimal) lastEvent().data().get("amount")).isEqualByComparingTo("900");

        Checkout.Refund refund = checkout.cancel(id);
        assertThat(refund.creditTnd()).isEqualByComparingTo("900");
        assertThat(lastEvent().type()).isEqualTo("payment.refunded");
        assertThat(lastEvent().data()).containsEntry("bookingId", id.toString())
                .containsEntry("userId", user).containsEntry("refundPercent", 100);
    }

    @Test
    void installmentsShareTheDiscountedPrice() {
        assertThat(pay("SEA10", 3, 1).amount()).isEqualByComparingTo("300");
        assertThat(pay(null, 3, 2).amount()).isEqualByComparingTo("300");
        assertThat(pay("SEA10", 3, 3).amount()).isEqualByComparingTo("300");
        assertThat((BigDecimal) lastEvent().data().get("amount")).isEqualByComparingTo("900");
        var plan = checkout.summary(id, user);
        assertThat(plan.totalTnd()).isEqualByComparingTo("900");
        assertThat(plan.bookingTotalTnd()).isEqualByComparingTo("1000");
        assertThat(plan.promoCode()).isEqualTo("SEA10");
    }

    @Test
    void codeCannotBeAddedAfterTheFirstInstallment() {
        pay(null, 2, 1);
        assertThatThrownBy(() -> pay("SEA10", 2, 2)).isInstanceOf(ApiException.class)
                .hasMessageContaining("first installment");
    }

    @Test
    void withoutCodeLoyaltyIsNotCalled() {
        assertThat(pay("  ", 1, 1).amount()).isEqualByComparingTo("1000");
        assertThat(received.get()).isNull();
    }

    @Test
    void refusedCodesChargeNothing() {
        assertThatThrownBy(() -> pay("NOPE", 1, 1)).hasMessageContaining("does not exist");
        assertThatThrownBy(() -> pay("OLD", 1, 1)).hasMessageContaining("expired");
        assertThatThrownBy(() -> pay("DOWN", 1, 1)).hasMessageContaining("cannot be checked now");
        assertThatThrownBy(() -> pay("FREE", 1, 1)).hasMessageContaining("above 0");
        verify(outbox, never()).enqueue(any());
        assertThat(pay(null, 1, 1).status()).isEqualTo(PaymentStatus.COMPLETED);
    }
}
