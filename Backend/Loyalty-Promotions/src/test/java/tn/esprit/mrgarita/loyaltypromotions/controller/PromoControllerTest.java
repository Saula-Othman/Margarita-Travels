package tn.esprit.mrgarita.loyaltypromotions.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import tn.esprit.mrgarita.loyaltypromotions.dto.LoyaltyAccountResponse;
import tn.esprit.mrgarita.loyaltypromotions.dto.PromoCodeResponse;
import tn.esprit.mrgarita.loyaltypromotions.exception.GlobalExceptionHandler;
import tn.esprit.mrgarita.loyaltypromotions.exception.GoneException;
import tn.esprit.mrgarita.loyaltypromotions.service.LoyaltyService;
import tn.esprit.mrgarita.loyaltypromotions.service.PromoService;

/** HTTP layer: status codes and the shared error format. */
class PromoControllerTest {

    private PromoService promoService;
    private LoyaltyService loyaltyService;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        promoService = mock(PromoService.class);
        loyaltyService = mock(LoyaltyService.class);
        mvc = MockMvcBuilders
                .standaloneSetup(new PromoController(promoService), new LoyaltyController(loyaltyService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void createReturns201() throws Exception {
        when(promoService.create(any())).thenReturn(
                new PromoCodeResponse("SUMMER26", 15, Instant.parse("2030-01-01T00:00:00Z"), true));

        mvc.perform(post("/promos").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"SUMMER26\",\"discountPct\":15,\"expiresAt\":\"2030-01-01T00:00:00Z\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("SUMMER26"));
    }

    @Test
    void invalidBodyReturns400() throws Exception {
        mvc.perform(post("/promos").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"X\",\"discountPct\":150}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.path").value("/promos"));
    }

    @Test
    void expiredCodeReturns410() throws Exception {
        when(promoService.validate("OLD")).thenThrow(new GoneException("Promo code OLD expired"));

        mvc.perform(post("/promos/validate").contentType(MediaType.APPLICATION_JSON).content("{\"code\":\"OLD\"}"))
                .andExpect(status().isGone())
                .andExpect(jsonPath("$.error").value("Gone"));
    }

    @Test
    void listReturnsTheCodes() throws Exception {
        when(promoService.list()).thenReturn(List.of(
                new PromoCodeResponse("SEA10", 10, Instant.parse("2030-01-01T00:00:00Z"), true)));

        mvc.perform(get("/promos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].code").value("SEA10"))
                .andExpect(jsonPath("$[0].active").value(true));
    }

    @Test
    void loyaltyBalanceOfUserWithoutPaymentIsZero() throws Exception {
        when(loyaltyService.getAccount("7")).thenReturn(new LoyaltyAccountResponse("7", 0, null));

        mvc.perform(get("/loyalty/7").principal(new TestingAuthenticationToken("7", "x", "ROLE_CLIENT")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.points").value(0));
    }
}
