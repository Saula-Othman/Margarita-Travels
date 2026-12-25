package tn.esprit.mrgarita.reviews.config;

import org.springframework.security.oauth2.jwt.Jwt;

import java.util.Collection;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** The user who makes the request, read from the Keycloak token. */
public record CurrentUser(String userId, Set<String> roles) {

    public static CurrentUser from(Jwt jwt) {
        Set<String> roles = Set.of();
        Map<String, Object> realmAccess = jwt.getClaimAsMap("realm_access");
        if (realmAccess != null && realmAccess.get("roles") instanceof Collection<?> list) {
            roles = list.stream().map(String::valueOf).collect(Collectors.toUnmodifiableSet());
        }
        return new CurrentUser(jwt.getSubject(), roles);
    }

    public boolean isStaff() {
        return roles.contains("AGENT") || roles.contains("ADMIN");
    }
}
