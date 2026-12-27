package tn.esprit.mrgarita.loyaltypromotions.controller;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tn.esprit.mrgarita.loyaltypromotions.entity.LoyaltyAccount;
import tn.esprit.mrgarita.loyaltypromotions.repository.LoyaltyAccountRepository;

/** Full Spring Security chain: who may read which loyalty balance. */
@SpringBootTest
class LoyaltySecurityTest {

    private static final String ALICE = "6f8c0d7d-659a-4c55-9214-72d7b42698a5";
    private static final String BOB = "b9640975-98ae-419b-8269-50a6c90266dc";

    @Autowired
    private WebApplicationContext context;
    @Autowired
    private LoyaltyAccountRepository accounts;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        accounts.deleteAll();
        accounts.save(LoyaltyAccount.builder().userId(ALICE).points(25).build());
    }

    @Test
    void noTokenIs401() throws Exception {
        mvc.perform(get("/loyalty/" + ALICE)).andExpect(status().isUnauthorized());
        mvc.perform(get("/loyalty/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void ownerReadsOwnBalance() throws Exception {
        mvc.perform(get("/loyalty/" + ALICE).with(jwt().jwt(token -> token.subject(ALICE))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.points").value(25));
    }

    @Test
    void meReturnsTheCallerBalance() throws Exception {
        mvc.perform(get("/loyalty/me").with(jwt().jwt(token -> token.subject(ALICE))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(ALICE));
    }

    @Test
    void meWithoutAccountHasZeroPoints() throws Exception {
        mvc.perform(get("/loyalty/me").with(jwt().jwt(token -> token.subject(BOB))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.points").value(0))
                .andExpect(jsonPath("$.userId").value(BOB));
    }

    @Test
    void promoListIsAdminOnly() throws Exception {
        mvc.perform(get("/promos")).andExpect(status().isUnauthorized());
        mvc.perform(get("/promos").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CLIENT"))))
                .andExpect(status().isForbidden());
        mvc.perform(get("/promos").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isOk());
    }

    @Test
    void promoCreationIsAdminOnly() throws Exception {
        String body = "{\"code\":\"SEA10\",\"discountPct\":10,\"expiresAt\":\"2030-01-01T00:00:00Z\"}";
        mvc.perform(post("/promos").contentType(MediaType.APPLICATION_JSON).content(body)
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CLIENT"))))
                .andExpect(status().isForbidden());
        mvc.perform(post("/promos").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void anotherUserCannotReadTheBalance() throws Exception {
        mvc.perform(get("/loyalty/" + ALICE).with(jwt().jwt(token -> token.subject(BOB))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void adminReadsAnyBalance() throws Exception {
        mvc.perform(get("/loyalty/" + ALICE)
                        .with(jwt().jwt(token -> token.subject(BOB)).authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isOk());
    }

    @Test
    void promoValidationStaysOpenForServiceCalls() throws Exception {
        // 404 (unknown code), not 401: other services can call /promos/validate without a user token
        mvc.perform(post("/promos/validate").contentType(MediaType.APPLICATION_JSON).content("{\"code\":\"NOPE\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void swaggerIsOpen() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/promos/validate']").exists())
                .andExpect(jsonPath("$.paths['/loyalty/me']").exists());
        mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
    }
}
