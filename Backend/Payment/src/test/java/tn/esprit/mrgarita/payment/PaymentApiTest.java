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

@SpringBootTest(properties={"payment.stripe.test-key=","payment.mail.from=agency@example.invalid"})
class PaymentApiTest {
    private static java.util.UUID bookingId(long value) {
        return new java.util.UUID(0x123456789abc4000L, Long.MIN_VALUE + value);
    }

    private static String subject(long value) {
        return new java.util.UUID(0xabcdef1234564000L, Long.MIN_VALUE + value).toString();
    }

    @MockitoBean BookingClient booking;
    @MockitoBean RabbitTemplate rabbit;
    @Autowired ObjectMapper mapper;
    @MockitoBean JwtDecoder decoder;
    @Autowired PaymentRepository payments;

    @Test
    void historyOnlyShowsOwnersPaymentsNewestFirst() throws Exception {
        for (long id : new long[]{81, 82, 81}) {
            payments.save(Payment.builder().bookingId(bookingId(90L + payments.count())).userId(subject(id))
                    .method(PaymentMethod.CASH).amount(BigDecimal.TEN)
                    .status(PaymentStatus.COMPLETED).build());
        }
        long latest = 89L + payments.count();
        var token = Jwt.withTokenValue("demo").header("alg", "RS256").claim("azp", "margarita-app")
                .claim("typ", "Bearer").expiresAt(Instant.now().plusSeconds(300));
        when(decoder.decode("demo")).thenReturn(token.subject(subject(81)).claim("userId", 82L).build());
        mvc.perform(get("/payments/me?size=1&userId=82").header("Authorization", "Bearer demo"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].bookingId").value(bookingId(latest).toString()))
                .andExpect(jsonPath("$.hasNext").value(true));
        mvc.perform(get("/payments/me?size=1&page=1").header("Authorization", "Bearer demo"))
                .andExpect(jsonPath("$.items[0].userId").value(subject(81)))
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
        when(decoder.decode("owner")).thenReturn(client(7));
        when(decoder.decode("staff")).thenReturn(Jwt.withTokenValue("staff").header("alg","RS256")
                .claim("azp","margarita-app").claim("typ","Bearer")
                .claim("realm_access",java.util.Map.of("roles",java.util.List.of("ADMIN")))
                .expiresAt(Instant.now().plusSeconds(300)).build());
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    private ResultActions pay(String number) throws Exception {
        return mvc.perform(post("/payments").header("Authorization","Bearer owner").contentType("application/json")
                .content("""
                        {"bookingId":"%s","method":"CARD","cardNumber":%s}
                        """.formatted(bookingId(42),number == null ? "null" : "\"" + number + "\"")));
    }

    private Jwt client(long userId) {
        return Jwt.withTokenValue("test").header("alg", "RS256").claim("azp", "margarita-app")
                .claim("typ", "Bearer").subject(subject(userId))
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
        when(booking.getBooking(bookingId(42))).thenReturn(
                new BookingDto(bookingId(42),subject(7), new BigDecimal("2700.00"), "PENDING", java.time.LocalDate.now().plusDays(60)));
        pay("4000000000000000").andExpect(status().isPaymentRequired())
                .andExpect(jsonPath("$.status").value("FAILED"))
                .andExpect(jsonPath("$.invoiceId").doesNotExist());

        var result = pay("4242424242424242").andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.amount").value(2700.0))
                .andReturn();
        var paid = mapper.readValue(result.getResponse().getContentAsByteArray(), PaymentResponse.class);
        mvc.perform(get("/payments/{id}", paid.id()).header("Authorization","Bearer owner")).andExpect(status().isOk())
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
        try(var document=org.apache.pdfbox.Loader.loadPDF(pdf)){
            var image=new org.apache.pdfbox.rendering.PDFRenderer(document).renderImageWithDPI(0,144);
            int w=image.getWidth(),h=image.getHeight();
            var luminance=new com.google.zxing.RGBLuminanceSource(w,h,image.getRGB(0,0,w,h,null,0,w));
            var bitmap=new com.google.zxing.BinaryBitmap(new com.google.zxing.common.HybridBinarizer(luminance));
            String url=new com.google.zxing.qrcode.QRCodeReader().decode(bitmap).getText();
            String verify=url.substring(url.indexOf("/invoices/"));
            mvc.perform(get(verify).header("Authorization","Bearer owner")).andExpect(status().isOk())
                    .andExpect(jsonPath("$.bookingId").value(bookingId(42).toString()));
            mvc.perform(get(verify).header("Authorization","Bearer other")).andExpect(status().isNotFound());
            mvc.perform(get(verify+"wrong").header("Authorization","Bearer owner")).andExpect(status().isNotFound());
        }
        String text = pdfText(pdf);
        org.junit.jupiter.api.Assertions.assertTrue(text.contains("2700,00 TND") && text.contains("Payé")
                && text.contains(bookingId(42).toString()) && text.contains("INV-"));
        java.nio.file.Files.write(java.nio.file.Path.of("target", "facture-demo.pdf"), pdf);
        mvc.perform(get(path).header("Authorization", "Bearer owner")).andExpect(status().isOk())
                .andExpect(jsonPath("$.pdfUrl").value("/payment" + path + "/pdf"))
                .andExpect(jsonPath("$.paymentId").value(paid.id().intValue()))
                .andExpect(jsonPath("$.amount").value(2700.0));
        pay("4242424242424242").andExpect(status().isConflict());
        mvc.perform(post("/payments/{id}/refund", paid.id()).header("Authorization","Bearer staff")).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REFUNDED"));
        mvc.perform(post("/payments/{id}/refund", paid.id()).header("Authorization","Bearer staff")).andExpect(status().isConflict());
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
        when(booking.getBooking(bookingId(42))).thenThrow(mock(FeignException.ServiceUnavailable.class));
        pay("4242424242424242").andExpect(status().isServiceUnavailable());
    }
    @Autowired tn.esprit.mrgarita.payment.finance.Delivery delivery;

    private ResultActions purchase(long bookingId, String method,int count,int index) throws Exception {
        return mvc.perform(post("/payments").header("Authorization","Bearer owner")
                .contentType("application/json").content("""
                    {"bookingId":"%s","method":"%s","installments":%d,"installmentNumber":%d,"currency":"EUR"}
                    """.formatted(bookingId(bookingId),method,count,index)));
    }

    @Test
    @org.springframework.transaction.annotation.Transactional
    void installmentJourney() throws Exception {
        var today=java.time.LocalDate.now(java.time.ZoneId.of("Africa/Tunis"));
        when(decoder.decode("owner")).thenReturn(client(57));
        when(booking.getBooking(bookingId(55))).thenReturn(new BookingDto(bookingId(55),subject(57),new BigDecimal("2700"),"PENDING",today.plusDays(80)));
        purchase(55,"CASH",3,1).andExpect(status().isCreated())
                .andExpect(jsonPath("$.amount").value(900.0)).andExpect(jsonPath("$.convertedAmount").value(270.0));
        delivery.remind(today.plusDays(27));
        delivery.remind(today.plusDays(27));
        mvc.perform(get("/payments/notifications").header("Authorization","Bearer owner"))
                .andExpect(jsonPath("$[?(@.message =~ /.*Échéance 2.*/)]").isNotEmpty());
        purchase(55,"CASH",3,2).andExpect(status().isCreated());
        mvc.perform(get("/payments/plans/"+bookingId(55)).header("Authorization","Bearer owner"))
                .andExpect(jsonPath("$.remainingTnd").value(900.0));
        mvc.perform(post("/payments/plans/"+bookingId(55)+"/cancel").header("Authorization","Bearer staff"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.creditTnd").value(1800.0));
        when(booking.getBooking(bookingId(56))).thenReturn(new BookingDto(bookingId(56),subject(57),new BigDecimal("100.01"),"PENDING",today.plusDays(20)));
        purchase(56,"WALLET",1,1).andExpect(status().isCreated());
        mvc.perform(get("/payments/plans/"+bookingId(56)+"/refund").header("Authorization","Bearer owner"))
                .andExpect(jsonPath("$.percent").value(75)).andExpect(jsonPath("$.creditTnd").value(75.01));
        mvc.perform(post("/payments/plans/"+bookingId(56)+"/cancel").header("Authorization","Bearer staff")).andExpect(status().isOk());
        mvc.perform(get("/payments/wallet").header("Authorization","Bearer owner")).andExpect(jsonPath("$.balanceTnd").value(1775.0));
        String range="?from="+today+"&to="+today;
        mvc.perform(get("/payments/admin/dashboard"+range).header("Authorization","Bearer staff"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.byMethod.WALLET").value(100.01));
        byte[] xlsx=mvc.perform(get("/payments/admin/report.xlsx"+range).header("Authorization","Bearer staff"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        try(var book=new org.apache.poi.xssf.usermodel.XSSFWorkbook(new java.io.ByteArrayInputStream(xlsx))){
            org.junit.jupiter.api.Assertions.assertTrue(book.getSheetAt(0).getLastRowNum()>=5);
        }
        byte[] pdf=mvc.perform(get("/payments/admin/report.pdf"+range).header("Authorization","Bearer staff"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        org.junit.jupiter.api.Assertions.assertTrue(pdfText(pdf).contains("Rapport financier"));
    }

    @Test
    void guardsRetriesAndRoles() throws Exception {
        var today=java.time.LocalDate.now(java.time.ZoneId.of("Africa/Tunis"));
        when(decoder.decode("owner")).thenReturn(client(77));
        when(booking.getBooking(bookingId(59))).thenReturn(new BookingDto(bookingId(59),subject(77),new BigDecimal("100.01"),"PENDING",today.plusDays(120)));
        purchase(59,"CASH",4,1).andExpect(status().isCreated());
        purchase(59,"CASH",4,1).andExpect(status().isConflict());
        purchase(59,"CASH",4,2).andExpect(status().isCreated());
        purchase(59,"CASH",4,3).andExpect(status().isCreated());
        purchase(59,"CASH",4,4).andExpect(status().isCreated()).andExpect(jsonPath("$.amount").value(25.01));
        mvc.perform(post("/payments/plans/"+bookingId(59)+"/cancel").header("Authorization","Bearer owner")).andExpect(status().isForbidden());
        mvc.perform(post("/payments/plans/"+bookingId(59)+"/cancel").header("Authorization","Bearer staff")).andExpect(status().isOk());
        mvc.perform(post("/payments/plans/"+bookingId(59)+"/cancel").header("Authorization","Bearer staff")).andExpect(status().isConflict());
        when(booking.getBooking(bookingId(60))).thenReturn(new BookingDto(bookingId(60),subject(9),BigDecimal.TEN,"PENDING",today.plusDays(15)));
        purchase(60,"CASH",1,1).andExpect(status().isNotFound());
        mvc.perform(get("/payments/admin/dashboard?from="+today+"&to="+today).header("Authorization","Bearer owner"))
                .andExpect(status().isForbidden());
    }

    @Test
    void refundThresholds(){
        org.junit.jupiter.api.Assertions.assertArrayEquals(new int[]{100,75,75,50,50,0},
            java.util.stream.IntStream.of(31,30,15,14,7,6).map(tn.esprit.mrgarita.payment.finance.Checkout::percent).toArray());
    }
    @Test
    void invalidPlansAndUnavailableStripe() throws Exception {
        var today=java.time.LocalDate.now(java.time.ZoneId.of("Africa/Tunis"));
        when(booking.getBooking(bookingId(65))).thenReturn(new BookingDto(bookingId(65),subject(7),BigDecimal.TEN,"PENDING",today.plusDays(15)));
        purchase(65,"CASH",2,1).andExpect(status().isConflict());
        purchase(65,"STRIPE_TEST",1,1).andExpect(status().isServiceUnavailable());
        mvc.perform(get("/payments/plans/"+bookingId(65)).header("Authorization","Bearer owner")).andExpect(status().isNotFound());
        mvc.perform(get("/payments/convert?amount=900&currency=USD").header("Authorization","Bearer owner"))
                .andExpect(jsonPath("$.converted").value(288.0));
    }
    @MockitoBean org.springframework.mail.javamail.JavaMailSender sender;

    @Test
    @org.springframework.transaction.annotation.Transactional
    void invoiceMailUsesVerifiedEmailAndIsNotRepeated() throws Exception {
        when(decoder.decode("owner")).thenReturn(Jwt.withTokenValue("verified").header("alg","RS256")
                .claim("azp","margarita-app").claim("typ","Bearer").subject(subject(101))
                .claim("email_verified",true).claim("email","sarra@example.invalid")
                .expiresAt(Instant.now().plusSeconds(300)).build());
        when(booking.getBooking(bookingId(101))).thenReturn(new BookingDto(bookingId(101),subject(101),BigDecimal.TEN,"PENDING"));
        var message=new jakarta.mail.internet.MimeMessage((jakarta.mail.Session)null);
        when(sender.createMimeMessage()).thenReturn(message);
        purchase(101,"CASH",1,1).andExpect(status().isCreated());
        delivery.process();
        delivery.process();
        verify(sender,times(1)).send(message);
        org.junit.jupiter.api.Assertions.assertEquals("sarra@example.invalid",message.getAllRecipients()[0].toString());
        var parts=(jakarta.mail.Multipart)message.getContent();
        org.junit.jupiter.api.Assertions.assertEquals("facture.pdf",parts.getBodyPart(1).getFileName());
    }
}
