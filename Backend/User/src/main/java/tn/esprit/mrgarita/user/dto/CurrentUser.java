package tn.esprit.mrgarita.user.dto;

import org.springframework.security.oauth2.jwt.Jwt;

/** The user who makes the request, read from the Keycloak token. */
public record CurrentUser(String userId, String email, String firstName, String lastName) {

    public static CurrentUser from(Jwt jwt) {
        return new CurrentUser(jwt.getSubject(), jwt.getClaimAsString("email"),
                jwt.getClaimAsString("given_name"), jwt.getClaimAsString("family_name"));
    }
}
