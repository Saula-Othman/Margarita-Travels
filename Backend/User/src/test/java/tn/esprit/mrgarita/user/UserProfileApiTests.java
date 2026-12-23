package tn.esprit.mrgarita.user;

import tn.esprit.mrgarita.user.entity.UserProfile;
import tn.esprit.mrgarita.user.repository.UserProfileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Full HTTP tests with the real security rules. Only the signature check is mocked:
 * "client-token" stands for a Keycloak token with the role CLIENT, and so on.
 */
@SpringBootTest
class UserProfileApiTests {

    @Autowired
    WebApplicationContext context;

    @Autowired
    UserProfileRepository repository;

    @MockitoBean
    JwtDecoder jwtDecoder;

    MockMvc mvc;

    @BeforeEach
    void setUp() {
        repository.deleteAll();
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        for (String role : List.of("CLIENT", "AGENT", "ADMIN")) {
            token(role.toLowerCase() + "-token", role, role.toLowerCase() + "@margarita.tn");
        }
    }

    private void token(String value, String role, String email) {
        when(jwtDecoder.decode(value)).thenReturn(Jwt.withTokenValue(value).header("alg", "RS256")
                .subject("id-" + role.toLowerCase())
                .claim("email", email).claim("given_name", "Test").claim("family_name", role)
                .claim("realm_access", Map.of("roles", List.of(role)))
                .build());
    }

    @Test
    void firstCallCreatesTheProfileFromTheTokenOnlyOnce() throws Exception {
        for (int i = 0; i < 2; i++) {
            mvc.perform(get("/users/me").header("Authorization", "Bearer client-token"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.userId").value("id-client"))
                    .andExpect(jsonPath("$.email").value("client@margarita.tn"))
                    .andExpect(jsonPath("$.firstName").value("Test"));
        }
        assertEquals(1, repository.count());
    }

    @Test
    void updateChangesOnlyMyProfileAndIgnoresUserIdInTheBody() throws Exception {
        repository.save(UserProfile.builder().userId("id-other").firstName("Other").build());

        mvc.perform(put("/users/me").header("Authorization", "Bearer client-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"userId":"id-other","firstName":"Sami","lastName":"Ali","phone":"+216 20 123 456"}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value("id-client"))
                .andExpect(jsonPath("$.firstName").value("Sami"));

        assertEquals("Other", repository.findByUserId("id-other").orElseThrow().getFirstName());
    }

    @Test
    void emailFollowsKeycloakAndEditedNameIsKept() throws Exception {
        mvc.perform(put("/users/me").header("Authorization", "Bearer client-token")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"firstName\":\"Sami\",\"lastName\":\"Ali\"}")).andExpect(status().isOk());
        token("client-token", "CLIENT", "new@margarita.tn");

        mvc.perform(get("/users/me").header("Authorization", "Bearer client-token"))
                .andExpect(jsonPath("$.email").value("new@margarita.tn"))
                .andExpect(jsonPath("$.firstName").value("Sami"));
    }

    @Test
    void invalidProfileIsRejected() throws Exception {
        mvc.perform(put("/users/me").header("Authorization", "Bearer client-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"\",\"lastName\":\"Ali\",\"phone\":\"abc\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.path").value("/users/me"));
    }

    @Test
    void rolesAreEnforced() throws Exception {
        repository.save(UserProfile.builder().userId("id-x").build());

        mvc.perform(get("/users/me")).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("A valid token is required"));

        check("client-token", "/users", 403);
        check("agent-token", "/users", 403);
        check("admin-token", "/users", 200);

        check("client-token", "/users/id-x", 403);
        check("agent-token", "/users/id-x", 200);
        check("admin-token", "/users/id-x", 200);
        check("admin-token", "/users/unknown", 404);
    }

    private void check(String token, String url, int expected) throws Exception {
        mvc.perform(get(url).header("Authorization", "Bearer " + token)).andExpect(status().is(expected));
    }

    @Test
    void swaggerIsPublic() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/users/me']").exists());
    }
}
