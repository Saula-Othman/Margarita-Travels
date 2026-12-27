package tn.esprit.mrgarita.apigateway;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.http.HttpMethod;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.reactive.server.SecurityMockServerConfigurers.springSecurity;

/**
 * Checks the rules by role. No service runs behind the gateway in this test,
 * so an allowed request ends with 404 (no route), and a refused one with 401 or 403.
 */
@SpringBootTest
class SecurityConfigTests {

    private static final int ALLOWED = 404;

    @Autowired
    ApplicationContext context;

    @MockitoBean
    ReactiveJwtDecoder jwtDecoder;

    WebTestClient client;

    @BeforeEach
    void setUp() {
        client = WebTestClient.bindToApplicationContext(context).apply(springSecurity()).build();
        for (String role : List.of("CLIENT", "AGENT", "ADMIN")) {
            when(jwtDecoder.decode(role)).thenReturn(Mono.just(Jwt.withTokenValue(role).header("alg", "RS256")
                    .subject("id").claim("realm_access", Map.of("roles", List.of(role))).build()));
        }
    }

    private void check(HttpMethod method, String url, String role, int expected) {
        client.method(method).uri(url)
                .headers(h -> {
                    if (role != null) {
                        h.setBearerAuth(role);
                    }
                })
                .exchange().expectStatus().isEqualTo(expected);
    }

    @Test
    void offersArePublicButOnlyAgentsAndAdminsManageThem() {
        check(HttpMethod.GET, "/cataloge/offers", null, ALLOWED);
        check(HttpMethod.POST, "/cataloge/offers", null, 401);
        check(HttpMethod.POST, "/cataloge/offers", "CLIENT", 403);
        check(HttpMethod.POST, "/cataloge/offers", "AGENT", ALLOWED);
    }

    @Test
    void theCatalogIsPublicAndNobodyChangesSeatsThroughTheGateway() {
        check(HttpMethod.GET, "/cataloge/destinations", null, ALLOWED);
        check(HttpMethod.GET, "/cataloge/transportations/3", null, ALLOWED);
        check(HttpMethod.PATCH, "/cataloge/offers/1/reserve", null, 401);
        for (String role : List.of("CLIENT", "AGENT", "ADMIN")) {
            check(HttpMethod.PATCH, "/cataloge/offers/1/reserve", role, 403);
            check(HttpMethod.PATCH, "/cataloge/transportations/1/release", role, 403);
        }
    }

    @Test
    void onlyTheFrontendCanCallFromABrowser() {
        client.options().uri("http://localhost:8080/cataloge/offers").header("Origin", "http://localhost:4200")
                .header("Access-Control-Request-Method", "PUT")
                .header("Access-Control-Request-Headers", "authorization,content-type")
                .exchange().expectStatus().isOk()
                .expectHeader().valueEquals("Access-Control-Allow-Origin", "http://localhost:4200");
        client.options().uri("http://localhost:8080/cataloge/offers").header("Origin", "http://other.example")
                .header("Access-Control-Request-Method", "PUT")
                .exchange().expectStatus().isForbidden();
    }

    @Test
    void userRules() {
        check(HttpMethod.GET, "/user/users/me", null, 401);
        check(HttpMethod.GET, "/user/users/me", "CLIENT", ALLOWED);
        check(HttpMethod.PUT, "/user/users/me", "CLIENT", ALLOWED);
        check(HttpMethod.GET, "/user/users", "CLIENT", 403);
        check(HttpMethod.GET, "/user/users", "AGENT", 403);
        check(HttpMethod.GET, "/user/users", "ADMIN", ALLOWED);
        check(HttpMethod.GET, "/user/users/id-x", "CLIENT", 403);
        check(HttpMethod.GET, "/user/users/id-x", "AGENT", ALLOWED);
    }
}
