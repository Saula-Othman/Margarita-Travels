package tn.esprit.mrgarita.loyaltypromotions.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import tn.esprit.mrgarita.loyaltypromotions.dto.BookingCancelledData;
import tn.esprit.mrgarita.loyaltypromotions.dto.EventEnvelope;
import tn.esprit.mrgarita.loyaltypromotions.dto.PaymentDoneData;
import tn.esprit.mrgarita.loyaltypromotions.messaging.BookingCancelledListener;

/** Points of a cancelled booking, with the real database tables (H2). */
@SpringBootTest
class CancellationTest {

    @Autowired
    private LoyaltyService service;
    @Autowired
    private BookingCancelledListener listener;
    @Autowired
    private MessageConverter converter;

    private final String user = UUID.randomUUID().toString();
    private final String booking = UUID.randomUUID().toString();

    private long pay(String bookingId, String amount) {
        return service.handlePaymentDone(new EventEnvelope<>(UUID.randomUUID().toString(), "payment.done",
                Instant.now(), new PaymentDoneData(1L, bookingId, user, new BigDecimal(amount))));
    }

    private EventEnvelope<BookingCancelledData> cancelled(String userId, Integer percent) {
        return new EventEnvelope<>(UUID.randomUUID().toString(), "booking.cancelled", Instant.now(),
                new BookingCancelledData(booking, userId, percent));
    }

    private long balance() {
        return service.getAccount(user).points();
    }

    @Test
    void fullRefundTakesBackOnlyThePointsOfThisBooking() {
        pay(booking, "259.90");
        pay(UUID.randomUUID().toString(), "100");

        assertThat(service.handleBookingCancelled(cancelled(user, 100))).isEqualTo(25);
        assertThat(balance()).isEqualTo(10);
    }

    @Test
    void partialRefundIsProportional() {
        pay(booking, "259.90");
        assertThat(service.handleBookingCancelled(cancelled(user, 50))).isEqualTo(12);
        assertThat(balance()).isEqualTo(13);
    }

    @Test
    void noRefundKeepsThePoints() {
        pay(booking, "100");
        assertThat(service.handleBookingCancelled(cancelled(user, 0))).isZero();
        assertThat(balance()).isEqualTo(10);
    }

    @Test
    void sameCancellationTwiceRemovesOnce() {
        pay(booking, "100");
        pay(UUID.randomUUID().toString(), "100");
        EventEnvelope<BookingCancelledData> event = cancelled(user, 100);
        service.handleBookingCancelled(event);
        service.handleBookingCancelled(event);
        service.handleBookingCancelled(cancelled(user, 100));
        assertThat(balance()).isEqualTo(10);
    }

    @Test
    void refundFromPaymentRemovesThePointsOnce() {
        pay(booking, "100");
        pay(UUID.randomUUID().toString(), "100");
        EventEnvelope<BookingCancelledData> refunded = new EventEnvelope<>(UUID.randomUUID().toString(),
                "payment.refunded", Instant.now(), new BookingCancelledData(booking, user, 100));
        assertThat(service.handleBookingCancelled(refunded)).isEqualTo(10);
        assertThat(service.handleBookingCancelled(cancelled(user, 100))).isZero();
        assertThat(balance()).isEqualTo(10);
    }

    @Test
    void cancellationBeforeThePaymentMessageStillCounts() {
        assertThat(service.handleBookingCancelled(cancelled(user, 80))).isZero();
        assertThat(pay(booking, "100")).isEqualTo(2);
        assertThat(balance()).isEqualTo(2);
    }

    @Test
    void anotherUserOrABadMessageChangesNothing() {
        pay(booking, "100");
        assertThat(service.handleBookingCancelled(cancelled("someone-else", 100))).isZero();
        assertThat(service.handleBookingCancelled(cancelled(user, null))).isZero();
        assertThat(service.handleBookingCancelled(cancelled(user, 101))).isZero();
        assertThat(balance()).isEqualTo(10);
    }

    @Test
    void paymentWithoutUserIsSkippedInsteadOfRetriedForever() {
        assertThat(service.handlePaymentDone(new EventEnvelope<>("no-user", "payment.done", Instant.now(),
                new PaymentDoneData(1L, booking, null, BigDecimal.TEN)))).isZero();
    }

    @Test
    @SuppressWarnings("unchecked")
    void readsTheMessageSentByBooking() throws Exception {
        pay(booking, "100");
        Message message = converter.toMessage(Map.of("eventId", UUID.randomUUID(), "type", "booking.cancelled",
                "occurredAt", Instant.now(),
                "data", Map.of("bookingId", UUID.fromString(booking), "userId", user, "refundPercent", 100)),
                new MessageProperties());
        message.getMessageProperties().setHeader("__TypeId__", "tn.esprit.mrgarita.booking.event.EventEnvelope");
        message.getMessageProperties().setInferredArgumentType(BookingCancelledListener.class
                .getMethod("onBookingCancelled", EventEnvelope.class).getGenericParameterTypes()[0]);

        listener.onBookingCancelled((EventEnvelope<BookingCancelledData>) converter.fromMessage(message));
        assertThat(balance()).isZero();
    }
}
