package tn.esprit.mrgarita.loyaltypromotions.messaging;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;
import tn.esprit.mrgarita.loyaltypromotions.dto.EventEnvelope;
import tn.esprit.mrgarita.loyaltypromotions.dto.PaymentDoneData;

/**
 * The payment.done message must be readable in the formats the Payment service
 * really sends: numeric paymentId, UUID bookingId, Keycloak sub as userId.
 */
class PaymentDoneEventFormatTest {

    private final JsonMapper mapper = JsonMapper.builder().build();

    private EventEnvelope<PaymentDoneData> read(String json) {
        return mapper.readValue(json, new TypeReference<EventEnvelope<PaymentDoneData>>() { });
    }

    @Test
    void readsTheMessageSentByPaymentService() {
        EventEnvelope<PaymentDoneData> event = read("""
                {"eventId":"2f6c","type":"payment.done","occurredAt":"2026-12-26T10:00:00Z",
                 "data":{"paymentId":12,"bookingId":"0b6ad0c2-5d0e-4f0a-8f3e-1d2b7a9c4e11",
                         "userId":"b9640975-98ae-419b-8269-50a6c90266dc","amount":259.90}}
                """);

        assertThat(event.data().userId()).isEqualTo("b9640975-98ae-419b-8269-50a6c90266dc");
        assertThat(event.data().bookingId()).isEqualTo("0b6ad0c2-5d0e-4f0a-8f3e-1d2b7a9c4e11");
        assertThat(event.data().amount()).isEqualByComparingTo(new BigDecimal("259.90"));
    }

    @Test
    void stillReadsTheOldNumericFormat() {
        EventEnvelope<PaymentDoneData> event = read("""
                {"eventId":"e1","type":"payment.done","occurredAt":"2026-12-26T10:00:00Z",
                 "data":{"paymentId":1,"bookingId":5,"userId":42,"amount":100}}
                """);

        assertThat(event.data().userId()).isEqualTo("42");
        assertThat(event.data().bookingId()).isEqualTo("5");
    }
}
