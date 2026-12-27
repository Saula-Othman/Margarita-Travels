package tn.esprit.mrgarita.margeritacataloge;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tn.esprit.mrgarita.margeritacataloge.config.CurrentUser;
import tn.esprit.mrgarita.margeritacataloge.dto.DestinationRequest;
import tn.esprit.mrgarita.margeritacataloge.dto.OfferRequest;
import tn.esprit.mrgarita.margeritacataloge.entity.OfferType;
import tn.esprit.mrgarita.margeritacataloge.service.DestinationService;
import tn.esprit.mrgarita.margeritacataloge.service.OfferService;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** HTTP tests with the real security rules. Only the signature of the Keycloak token is simulated. */
@SpringBootTest
class CatalogeSecurityTests {

    private static final CurrentUser OWNER = new CurrentUser("id-owner", false);

    @Autowired
    WebApplicationContext context;

    @Autowired
    DestinationService destinationService;

    @Autowired
    OfferService offerService;

    @MockitoBean
    JwtDecoder jwtDecoder;

    MockMvc mvc;
    Long destinationId;
    Long offerId;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        token("client", "CLIENT");
        token("owner", "AGENT");
        token("agent", "AGENT");
        token("admin", "ADMIN");
        destinationId = destinationService.create(
                new DestinationRequest("Test", UUID.randomUUID().toString()), OWNER).id();
        offerId = offerService.create(new OfferRequest("Test offer", OfferType.TOUR, new BigDecimal("100"), 5,
                destinationId), OWNER).id();
    }

    private void token(String name, String role) {
        when(jwtDecoder.decode(name)).thenReturn(Jwt.withTokenValue(name).header("alg", "RS256")
                .subject("id-" + name).claim("realm_access", Map.of("roles", List.of(role))).build());
    }

    private void check(MockHttpServletRequestBuilder request, String token, int expected) throws Exception {
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        mvc.perform(request).andExpect(status().is(expected));
    }

    /** The body still has a userId, like an old client: it must be ignored. */
    private String offer() {
        return "{\"title\":\"New\",\"type\":\"TOUR\",\"price\":50,\"availableSeats\":3,\"destinationId\":"
                + destinationId + ",\"userId\":\"id-someone-else\"}";
    }

    @Test
    void readingIsPublic() throws Exception {
        for (String url : List.of("/offers", "/offers/" + offerId, "/offers/" + offerId + "/availability?seats=2",
                "/destinations", "/transportations", "/v3/api-docs")) {
            check(get(url), null, 200);
        }
    }

    @Test
    void onlyAgentsAndAdminsAdd() throws Exception {
        check(post("/offers").contentType(MediaType.APPLICATION_JSON).content(offer()), null, 401);
        check(post("/offers").contentType(MediaType.APPLICATION_JSON).content(offer()), "client", 403);
        check(post("/destinations").contentType(MediaType.APPLICATION_JSON).content("{}"), "client", 403);
        check(delete("/transportations/1"), "client", 403);
    }

    @Test
    void theOwnerComesFromTheToken() throws Exception {
        mvc.perform(post("/offers").header("Authorization", "Bearer agent")
                        .contentType(MediaType.APPLICATION_JSON).content(offer()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.userId").value("id-agent"));
    }

    @Test
    void anAgentChangesOnlyTheirOwnOffers() throws Exception {
        mvc.perform(put("/offers/" + offerId).header("Authorization", "Bearer agent")
                        .contentType(MediaType.APPLICATION_JSON).content(offer()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Only the agent who created it, or an admin, can change it"));
        check(delete("/offers/" + offerId), "agent", 403);
        check(delete("/destinations/" + destinationId), "agent", 403);

        check(put("/offers/" + offerId).contentType(MediaType.APPLICATION_JSON).content(offer()), "owner", 200);
        check(delete("/offers/" + offerId), "admin", 204);
    }

    @Test
    void bookingReservesSeatsWithoutToken() throws Exception {
        mvc.perform(patch("/offers/" + offerId + "/reserve")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"seats\":2}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.availableSeats").value(3));
    }
}
