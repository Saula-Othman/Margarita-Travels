package tn.esprit.mrgarita.booking;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tn.esprit.mrgarita.booking.client.CatalogueClient;
import tn.esprit.mrgarita.booking.config.DefaultPolicies;
import tn.esprit.mrgarita.booking.dto.OfferResponse;
import tn.esprit.mrgarita.booking.entity.Booking;
import tn.esprit.mrgarita.booking.entity.BookingItem;
import tn.esprit.mrgarita.booking.entity.BookingStatus;
import tn.esprit.mrgarita.booking.entity.CancellationPolicy;
import tn.esprit.mrgarita.booking.repository.BookingRepository;
import tn.esprit.mrgarita.booking.repository.CancellationPolicyRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Full HTTP tests with the real security rules. Only the signature check is mocked:
 * "client-token" stands for a Keycloak token with the role CLIENT, and so on.
 */
@SpringBootTest
class BookingSecurityTests {

    @Autowired
    WebApplicationContext context;

    @Autowired
    BookingRepository bookings;

    @Autowired
    CancellationPolicyRepository policies;

    @MockitoBean
    JwtDecoder jwtDecoder;

    @MockitoBean
    RabbitTemplate rabbitTemplate;

    @MockitoBean
    CatalogueClient catalogue;

    MockMvc mvc;
    CancellationPolicy policy;
    String mine;
    String other;

    @BeforeEach
    void setUp() {
        bookings.deleteAll();
        policies.deleteAll();
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        for (String role : List.of("CLIENT", "AGENT", "ADMIN")) {
            String name = role.toLowerCase();
            when(jwtDecoder.decode(name + "-token")).thenReturn(Jwt.withTokenValue(name + "-token")
                    .header("alg", "RS256").subject("id-" + name)
                    .claim("realm_access", Map.of("roles", List.of(role))).build());
        }
        when(jwtDecoder.decode("old-token")).thenThrow(new BadJwtException("expired"));
        when(catalogue.getOffer(any(), anyInt())).thenReturn(new OfferResponse("1", null, new BigDecimal("100"), true));

        policy = policies.save(CancellationPolicy.builder().deadlineHours(48).refundPercent(80).build());
        mine = save("id-client");
        other = save("id-other");
    }

    private String save(String userId) {
        Booking booking = Booking.builder().userId(userId).status(BookingStatus.CONFIRMED)
                .totalPrice(new BigDecimal("100")).cancellationPolicy(policy).build();
        booking.getItems().add(BookingItem.builder().offerId("1").quantity(1).unitPrice(new BigDecimal("100"))
                .startDate(LocalDate.now().plusDays(60)).booking(booking).build());
        return bookings.save(booking).getId();
    }

    private void check(MockHttpServletRequestBuilder request, String token, int expected) throws Exception {
        mvc.perform(request.header("Authorization", "Bearer " + token)).andExpect(status().is(expected));
    }

    private MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(body);
    }

    @Test
    void clientCannotConfirmABookingWithoutPaying() throws Exception {
        String body = "{\"status\":\"CONFIRMED\"}";
        mvc.perform(json(patch("/bookings/" + mine + "/status"), body)).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("A valid token is required"))
                .andExpect(jsonPath("$.path").value("/bookings/" + mine + "/status"));
        check(json(patch("/bookings/" + mine + "/status"), body), "client-token", 403);
        check(json(patch("/bookings/" + mine + "/status"), body), "agent-token", 200);
    }

    @Test
    void clientOnlySeesAndCancelsHisOwnBookings() throws Exception {
        check(get("/bookings/" + mine), "client-token", 200);
        check(get("/bookings/" + other), "client-token", 404);
        check(patch("/bookings/" + other + "/cancel"), "client-token", 404);
        assertEquals(BookingStatus.CONFIRMED, bookings.findById(other).orElseThrow().getStatus());

        mvc.perform(patch("/bookings/" + mine + "/cancel").header("Authorization", "Bearer client-token"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.refundPercent").value(80));
        check(patch("/bookings/" + other + "/cancel"), "admin-token", 200);
    }

    @Test
    void listDependsOnTheRole() throws Exception {
        mvc.perform(get("/bookings").header("Authorization", "Bearer client-token"))
                .andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].id").value(mine));
        mvc.perform(get("/bookings").header("Authorization", "Bearer agent-token"))
                .andExpect(jsonPath("$.length()").value(2));
        check(get("/bookings").param("userId", "id-other"), "client-token", 403);
        mvc.perform(get("/bookings")).andExpect(status().isUnauthorized());
    }

    @Test
    void clientBooksOnlyForHimself() throws Exception {
        String body = """
                {"userId":"%s","cancellationPolicyId":"%s","items":[{"offerId":"1","quantity":1,"startDate":"2099-01-01"}]}""";
        check(json(post("/bookings"), body.formatted("id-other", policy.getId())), "client-token", 403);
        mvc.perform(json(post("/bookings"), body.formatted("id-client", policy.getId()))
                        .header("Authorization", "Bearer client-token"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.createdAt").value(endsWith("Z")));
    }

    @Test
    void aTripInThePastIsRefusedBeforeTakingSeats() throws Exception {
        String body = """
                {"userId":"id-client","cancellationPolicyId":"%s","items":[{"offerId":"1","quantity":1,"startDate":"%s"}]}""";
        mvc.perform(json(post("/bookings"), body.formatted(policy.getId(), LocalDate.now().minusDays(2)))
                        .header("Authorization", "Bearer client-token"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(startsWith("items[0].startDate: ")));
        verifyNoInteractions(catalogue);
    }

    @Test
    void errorsHaveTheFormatOfTheTeam() throws Exception {
        mvc.perform(patch("/bookings/unknown/cancel").header("Authorization", "Bearer agent-token"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Booking not found: unknown"))
                .andExpect(jsonPath("$.path").value("/bookings/unknown/cancel"))
                .andExpect(jsonPath("$.timestamp").exists());
        mvc.perform(delete("/cancellation-policies/" + policy.getId()).header("Authorization", "Bearer agent-token"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.message").exists());
        mvc.perform(json(post("/bookings"), "not json").header("Authorization", "Bearer client-token"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").exists());
    }

    @Test
    void anEmptyDatabaseGetsThreePoliciesOnce() {
        bookings.deleteAll();
        policies.deleteAll();
        DefaultPolicies defaults = new DefaultPolicies(policies);
        defaults.run(null);
        defaults.run(null);
        assertEquals(3, policies.count());
    }

    @Test
    void paymentStillReadsABookingWithoutToken() throws Exception {
        mvc.perform(get("/bookings/" + mine)).andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value("id-client"))
                .andExpect(jsonPath("$.totalPrice").value(100))
                .andExpect(jsonPath("$.departureDate").exists());
        check(get("/bookings/" + mine), "old-token", 401);
        mvc.perform(patch("/bookings/" + mine + "/cancel")).andExpect(status().isUnauthorized());
    }

    @Test
    void onlyStaffChangeThePolicies() throws Exception {
        String body = "{\"deadlineHours\":24,\"refundPercent\":50}";
        check(get("/cancellation-policies"), "client-token", 200);
        check(json(post("/cancellation-policies"), body), "client-token", 403);
        check(delete("/cancellation-policies/" + policy.getId()), "client-token", 403);
        check(json(post("/cancellation-policies"), body), "agent-token", 201);
    }
}
