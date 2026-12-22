package tn.esprit.mrgarita.payment;

import feign.FeignException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tn.esprit.mrgarita.payment.client.BookingClient;
import tn.esprit.mrgarita.payment.dto.BookingDto;
import tn.esprit.mrgarita.payment.dto.PaymentResponse;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.Instant;
import org.springframework.security.oauth2.jwt.*;
import tn.esprit.mrgarita.payment.entity.*;
import tn.esprit.mrgarita.payment.repository.PaymentRepository;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
class PaymentApiTest {
    @MockitoBean BookingClient booking;
    @MockitoBean RabbitTemplate rabbit;
    @Autowired ObjectMapper mapper;
    @MockitoBean JwtDecoder decoder;
    @Autowired PaymentRepository payments;

    @Test
    void historyOnlyShowsOwnersPaymentsNewestFirst() throws Exception {
        for (long id : new long[]{81, 82, 81}) {
            payments.save(Payment.builder().bookingId(90L + payments.count()).userId(id)
                    .method(PaymentMethod.CASH).amount(BigDecimal.TEN)
                    .status(PaymentStatus.COMPLETED).build());
        }
        long latest = 89L + payments.count();
        var token = Jwt.withTokenValue("demo").header("alg", "RS256").claim("azp", "margarita-app")
                .claim("typ", "Bearer").expiresAt(Instant.now().plusSeconds(300));
        when(decoder.decode("demo")).thenReturn(token.claim("userId", 81L).build());
        mvc.perform(get("/payments/me?size=1&userId=82").header("Authorization", "Bearer demo"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].bookingId").value((int) latest))
                .andExpect(jsonPath("$.hasNext").value(true));
        mvc.perform(get("/payments/me?size=1&page=1").header("Authorization", "Bearer demo"))
                .andExpect(jsonPath("$.items[0].userId").value(81))
                .andExpect(jsonPath("$.hasNext").value(false));
        mvc.perform(get("/payments/me?size=51").header("Authorization", "Bearer demo"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void historyRequiresLinkedIdentity() throws Exception {
        mvc.perform(get("/payments/me")).andExpect(status().isUnauthorized());
        when(decoder.decode("bad")).thenThrow(new JwtException("invalid"));
        mvc.perform(get("/payments/me").header("Authorization", "Bearer bad"))
                .andExpect(status().isUnauthorized());
        when(decoder.decode("anonymous")).thenReturn(Jwt.withTokenValue("anonymous")
                .header("alg", "RS256").claim("azp", "margarita-app").claim("typ", "Bearer")
                .expiresAt(Instant.now().plusSeconds(300)).build());
        mvc.perform(get("/payments/me").header("Authorization", "Bearer anonymous"))
                .andExpect(status().isForbidden());
    }
    MockMvc mvc;

    @BeforeEach
    void setup(@Autowired WebApplicationContext context) {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    private ResultActions pay(String number) throws Exception {
        return mvc.perform(post("/payments").contentType("application/json")
                .content("""
                        {"bookingId":42,"method":"CARD","cardNumber":%s}
                        """.formatted(number == null ? "null" : "\"" + number + "\"")));
    }

    private Jwt client(long userId) {
        return Jwt.withTokenValue("test").header("alg", "RS256").claim("azp", "margarita-app")
                .claim("typ", "Bearer").claim("userId", userId)
                .expiresAt(Instant.now().plusSeconds(300)).build();
    }

    private String pdfText(byte[] bytes) throws Exception {
        try (var document = org.apache.pdfbox.Loader.loadPDF(bytes)) {
            org.junit.jupiter.api.Assertions.assertEquals(1, document.getNumberOfPages());
            return new org.apache.pdfbox.text.PDFTextStripper().getText(document);
        }
    }

    @Test
    void declinedThenPaidInvoicedAndRefundedOnce() throws Exception {
        when(booking.getBooking(42L)).thenReturn(
                new BookingDto(42L, 7L, new BigDecimal("2700.00"), "PENDING"));
        pay("4000000000000000").andExpect(status().isPaymentRequired())
                .andExpect(jsonPath("$.status").value("FAILED"))
                .andExpect(jsonPath("$.invoiceId").doesNotExist());

        var result = pay("4242424242424242").andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.amount").value(2700.0))
                .andReturn();
        var paid = mapper.readValue(result.getResponse().getContentAsByteArray(), PaymentResponse.class);
        mvc.perform(get("/payments/{id}", paid.id())).andExpect(status().isOk())
                .andExpect(jsonPath("$.invoiceId").value(paid.invoiceId().intValue()));
        when(decoder.decode("owner")).thenReturn(client(7));
        when(decoder.decode("other")).thenReturn(client(8));
        String path = "/invoices/" + paid.invoiceId();
        for (String url : new String[]{path, path + "/pdf"}) {
            mvc.perform(get(url)).andExpect(status().isUnauthorized());
            mvc.perform(get(url).header("Authorization", "Bearer other")).andExpect(status().isNotFound());
        }
        byte[] pdf = mvc.perform(get(path + "/pdf").header("Authorization", "Bearer owner"))
                .andExpect(status().isOk()).andExpect(content().contentType("application/pdf"))
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(header().string("Content-Disposition",
                        "attachment; filename=\"facture-" + paid.invoiceId() + ".pdf\""))
                .andReturn().getResponse().getContentAsByteArray();
        String text = pdfText(pdf);
        org.junit.jupiter.api.Assertions.assertTrue(text.contains("2700,00 TND") && text.contains("Payé")
                && text.contains("#42") && text.contains("INV-"));
        java.nio.file.Files.write(java.nio.file.Path.of("target", "facture-demo.pdf"), pdf);
        mvc.perform(get(path).header("Authorization", "Bearer owner")).andExpect(status().isOk())
                .andExpect(jsonPath("$.pdfUrl").value("/payment" + path + "/pdf"))
                .andExpect(jsonPath("$.paymentId").value(paid.id().intValue()))
                .andExpect(jsonPath("$.amount").value(2700.0));
        pay("4242424242424242").andExpect(status().isConflict());
        mvc.perform(post("/payments/{id}/refund", paid.id())).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REFUNDED"));
        mvc.perform(post("/payments/{id}/refund", paid.id())).andExpect(status().isConflict());
        byte[] refunded = mvc.perform(get(path + "/pdf").header("Authorization", "Bearer owner"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        org.junit.jupiter.api.Assertions.assertTrue(pdfText(refunded).contains("Remboursé le"));
    }

    @Test
    void invalidCardRejectedBeforeBookingLookup() throws Exception {
        pay(null).andExpect(status().isBadRequest());
        pay("   ").andExpect(status().isBadRequest());
        pay("abc").andExpect(status().isBadRequest());
        verifyNoInteractions(booking);
    }

    @Test
    void bookingUnavailable() throws Exception {
        when(booking.getBooking(42L)).thenThrow(mock(FeignException.ServiceUnavailable.class));
        pay("4242424242424242").andExpect(status().isServiceUnavailable());
    }
}
