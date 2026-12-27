package tn.esprit.mrgarita.margeritacataloge.config;

import org.springframework.security.core.Authentication;

/** The signed-in agent or admin, read from the Keycloak token (claim "sub"). */
public record CurrentUser(String userId, boolean admin) {

    public static CurrentUser from(Authentication authentication) {
        return new CurrentUser(authentication.getName(), authentication.getAuthorities().stream()
                .anyMatch(role -> "ROLE_ADMIN".equals(role.getAuthority())));
    }

    /** An agent changes only what they created. An admin changes everything. */
    public void checkOwner(String ownerId) {
        if (!admin && !userId.equals(ownerId)) {
            throw new ForbiddenException("Only the agent who created it, or an admin, can change it");
        }
    }
}
