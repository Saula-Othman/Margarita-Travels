package tn.esprit.mrgarita.reviews;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tn.esprit.mrgarita.reviews.messaging.EventEnvelope;
import tn.esprit.mrgarita.reviews.repository.ReviewEligibilityRepository;
import tn.esprit.mrgarita.reviews.repository.ReviewRepository;
import tn.esprit.mrgarita.reviews.service.EligibilityService;
import tn.esprit.mrgarita.reviews.service.translation.Translator;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Full HTTP tests with the real security rules. Only the token signature and LibreTranslate
 * are mocked: "client-token" stands for a Keycloak token with the role CLIENT, and so on.
 */
@SpringBootTest
class ReviewApiTests {

    @Autowired
    WebApplicationContext context;

    @Autowired
    ReviewRepository reviewRepository;

    @Autowired
    ReviewEligibilityRepository eligibilityRepository;

    @Autowired
    EligibilityService eligibilityService;

    @MockitoBean
    JwtDecoder jwtDecoder;

    @MockitoBean
    Translator translator;

    MockMvc mvc;

    @BeforeEach
    void setUp() {
        reviewRepository.deleteAll();
        eligibilityRepository.deleteAll();
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        token("client-token", "id-client", "CLIENT");
        token("other-token", "id-other", "CLIENT");
        token("agent-token", "id-agent", "AGENT");
        token("admin-token", "id-admin", "ADMIN");
        when(translator.detect(anyString())).thenReturn(Optional.of("fr"));
    }

    private void token(String value, String userId, String role) {
        when(jwtDecoder.decode(value)).thenReturn(Jwt.withTokenValue(value).header("alg", "RS256")
                .subject(userId).claim("realm_access", Map.of("roles", List.of(role))).build());
    }

    private void travelled(String userId, long offerId) {
        eligibilityService.register(new EventEnvelope("evt-" + userId + offerId, "booking.completed", Instant.now(),
                Map.of("bookingId", "booking-" + userId + "-" + offerId, "userId", userId, "offerId", offerId)));
    }

    private ResultActions send(String token, String json) throws Exception {
        return mvc.perform(post("/reviews").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private long createReview(String token, long offerId, int rating, String comment) throws Exception {
        String body = send(token, "{\"offerId\":" + offerId + ",\"rating\":" + rating + ",\"comment\":\"" + comment + "\"}")
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return Long.parseLong(body.replaceAll(".*\"id\":(\\d+).*", "$1"));
    }

    @Test
    void aClientCanReviewOnlyAfterTheTripAndOnlyOnce() throws Exception {
        send("client-token", "{\"offerId\":12,\"rating\":5,\"comment\":\"Super\"}")
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("You can review this offer after your trip."));

        travelled("id-client", 12);
        send("client-token", "{\"offerId\":12,\"rating\":5,\"comment\":\"Super voyage\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.userId").value("id-client"))
                .andExpect(jsonPath("$.status").value("VISIBLE"))
                .andExpect(jsonPath("$.originalLanguage").value("fr"));

        send("client-token", "{\"offerId\":12,\"rating\":4,\"comment\":\"Encore\"}")
                .andExpect(status().isConflict());
    }

    /** The exact format sent by Booking: IDs as text and a list of offers. */
    @Test
    void theMessageOfBookingUnlocksEveryOfferOfTheTrip() throws Exception {
        eligibilityService.register(new EventEnvelope("evt-1", "booking.completed", Instant.now(),
                Map.of("bookingId", "e6ec599a-693a-423c-b52d-5d29f5d645b5", "userId", "id-client",
                        "offerIds", List.of("12", "15"))));

        createReview("client-token", 12, 5, "Super");
        createReview("client-token", 15, 4, "Bien");
        send("client-token", "{\"offerId\":16,\"rating\":5}").andExpect(status().isForbidden());
    }

    @Test
    void theSameBookingMessageTwiceIsSavedOnce() {
        travelled("id-client", 12);
        travelled("id-client", 12);
        assertEquals(1, eligibilityRepository.count());
    }

    @Test
    void invalidReviewsAreRejected() throws Exception {
        travelled("id-client", 12);
        send("client-token", "{\"offerId\":12,\"rating\":6,\"comment\":\"Bien\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.path").value("/reviews"));
        send("client-token", "{\"offerId\":12,\"rating\":1,\"comment\":\"Hôtel de m.e.r.d.e\"}")
                .andExpect(status().isBadRequest());
        send("client-token", "{\"offerId\":12,\"rating\":5,\"criteria\":[{\"criterionId\":999,\"score\":4}]}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void listAndStatsArePublicAndHiddenReviewsAreNotCounted() throws Exception {
        travelled("id-client", 12);
        travelled("id-other", 12);
        createReview("client-token", 12, 5, "Parfait");
        long bad = createReview("other-token", 12, 2, "Bof");

        mvc.perform(get("/offers/12/reviews")).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2));
        mvc.perform(get("/offers/12/reviews/stats")).andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(2))
                .andExpect(jsonPath("$.average").value(3.5))
                .andExpect(jsonPath("$.distribution['5']").value(1));

        mvc.perform(patch("/reviews/" + bad + "/status").header("Authorization", "Bearer agent-token")
                .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"HIDDEN\"}")).andExpect(status().isOk());
        mvc.perform(get("/offers/12/reviews/stats")).andExpect(jsonPath("$.count").value(1));
        mvc.perform(get("/offers/12/reviews?sort=worst")).andExpect(jsonPath("$.content[0].rating").value(5));
    }

    @Test
    void onlyTheAuthorEditsAndStaffCanDelete() throws Exception {
        travelled("id-client", 12);
        long id = createReview("client-token", 12, 3, "Moyen");

        mvc.perform(put("/reviews/" + id).header("Authorization", "Bearer other-token")
                .contentType(MediaType.APPLICATION_JSON).content("{\"offerId\":12,\"rating\":1}"))
                .andExpect(status().isForbidden());
        mvc.perform(put("/reviews/" + id).header("Authorization", "Bearer client-token")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"offerId\":12,\"rating\":4,\"comment\":\"Mieux\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.rating").value(4));

        mvc.perform(delete("/reviews/" + id).header("Authorization", "Bearer other-token"))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/reviews/" + id).header("Authorization", "Bearer agent-token"))
                .andExpect(status().isNoContent());
        assertEquals(0, reviewRepository.count());
    }

    @Test
    void reportThenTheAgentDecides() throws Exception {
        travelled("id-client", 12);
        long id = createReview("client-token", 12, 1, "Décevant");

        mvc.perform(post("/reviews/" + id + "/report").header("Authorization", "Bearer client-token")
                .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"test\"}")).andExpect(status().isBadRequest());
        mvc.perform(post("/reviews/" + id + "/report").header("Authorization", "Bearer other-token")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Insultes\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("REPORTED"));
        mvc.perform(post("/reviews/" + id + "/report").header("Authorization", "Bearer other-token")
                .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Encore\"}")).andExpect(status().isConflict());

        mvc.perform(get("/reviews?status=REPORTED").header("Authorization", "Bearer agent-token"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1));
        mvc.perform(get("/reviews").header("Authorization", "Bearer client-token")).andExpect(status().isForbidden());
    }

    @Test
    void anAgentRepliesEditsAndDeletesTheReply() throws Exception {
        travelled("id-client", 12);
        long id = createReview("client-token", 12, 5, "Hôtel magnifique");
        mvc.perform(get("/reviews/" + id)).andExpect(jsonPath("$.reply").doesNotExist());

        mvc.perform(post("/reviews/" + id + "/reply").header("Authorization", "Bearer client-token")
                .contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"x\"}")).andExpect(status().isForbidden());

        mvc.perform(post("/reviews/" + id + "/reply").header("Authorization", "Bearer agent-token")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"Merci beaucoup !\"}"))
                .andExpect(status().is2xxSuccessful())
                .andExpect(jsonPath("$.reply.content").value("Merci beaucoup !"))
                .andExpect(jsonPath("$.reply.agentId").value("id-agent"));

        mvc.perform(put("/reviews/" + id + "/reply").header("Authorization", "Bearer agent-token")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"Merci, à bientôt\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reply.content").value("Merci, à bientôt"));

        mvc.perform(delete("/reviews/" + id + "/reply").header("Authorization", "Bearer agent-token"))
                .andExpect(status().is2xxSuccessful());
        mvc.perform(get("/reviews/" + id)).andExpect(jsonPath("$.reply").doesNotExist());
    }

    @Test
    void reviewsAreTranslatedOnDemandAndTheTranslationIsKept() throws Exception {
        travelled("id-client", 12);
        createReview("client-token", 12, 5, "Super séjour");
        when(translator.translate(eq("Super séjour"), eq("fr"), eq("en"))).thenReturn(Optional.of("Great stay"));

        mvc.perform(get("/offers/12/reviews?lang=en")).andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].comment").value("Great stay"))
                .andExpect(jsonPath("$.content[0].language").value("en"))
                .andExpect(jsonPath("$.content[0].translated").value(true));

        when(translator.translate(anyString(), any(), anyString())).thenReturn(Optional.empty());
        mvc.perform(get("/offers/12/reviews?lang=en"))
                .andExpect(jsonPath("$.content[0].comment").value("Great stay"));
        mvc.perform(get("/offers/12/reviews?lang=de")).andExpect(status().isBadRequest());
    }

    @Test
    void rolesAreEnforced() throws Exception {
        mvc.perform(post("/reviews").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("A valid token is required"));
        send("agent-token", "{\"offerId\":12,\"rating\":5}").andExpect(status().isForbidden());

        mvc.perform(get("/bad-words").header("Authorization", "Bearer agent-token")).andExpect(status().isForbidden());
        mvc.perform(get("/bad-words").header("Authorization", "Bearer admin-token")).andExpect(status().isOk());
        mvc.perform(post("/bad-words").header("Authorization", "Bearer admin-token")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"word\":\"Nuuul\",\"language\":\"FR\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.word").value("nul"));

        mvc.perform(get("/criteria").header("Authorization", "Bearer client-token"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(4));
        mvc.perform(post("/criteria").header("Authorization", "Bearer agent-token")
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Wifi\"}")).andExpect(status().isForbidden());
    }

    @Test
    void eligibleOffersListWhatICanStillReview() throws Exception {
        travelled("id-client", 12);
        travelled("id-client", 13);
        createReview("client-token", 12, 4, "Bien");

        mvc.perform(get("/reviews/me/eligible").header("Authorization", "Bearer client-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].offerId").value(13));
        mvc.perform(get("/reviews/me").header("Authorization", "Bearer client-token"))
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void swaggerIsPublic() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/reviews']").exists());
    }
}
