package tn.esprit.mrgarita.reclamation.config;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SecurityConfigTest {
    @Test
    void extraitLesRolesDuRealmKeycloak() {
        Jwt jwt = token().claim("realm_access",
                Map.of("roles", List.of("CLIENT", "AGENT", "ADMIN", "other", "AGENT", 42))).build();

        assertEquals(List.of("ROLE_CLIENT", "ROLE_AGENT", "ROLE_ADMIN"),
                SecurityConfig.realmAuthorities(jwt).stream().map(GrantedAuthority::getAuthority).toList());
    }

    @Test
    void ignoreLesRolesHorsDuRealm() {
        Jwt jwt = token().claim("resource_access",
                Map.of("reclamation", Map.of("roles", List.of("ADMIN")))).build();

        assertEquals(List.of(), SecurityConfig.realmAuthorities(jwt));
    }

    private Jwt.Builder token() {
        return Jwt.withTokenValue("test-token").header("alg", "RS256").subject("client-keycloak");
    }
}
