package tn.esprit.mrgarita.margeritacataloge.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * The service checks the Keycloak token itself, even if the gateway already did:
 * port 8082 can also be called directly. Who owns an offer is checked in the services.
 */
@Configuration
@RequiredArgsConstructor
public class SecurityConfig {

    private final ObjectMapper objectMapper;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/actuator/**", "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html")
                        .permitAll()
                        // everyone can look at the catalog
                        .requestMatchers(HttpMethod.GET, "/offers/**", "/destinations/**", "/transportations/**")
                        .permitAll()
                        // Booking takes and gives back seats with OpenFeign and sends no token.
                        // The gateway refuses these two addresses, so clients cannot reach them.
                        .requestMatchers(HttpMethod.PATCH, "/offers/*/reserve", "/offers/*/release",
                                "/transportations/*/reserve", "/transportations/*/release").permitAll()
                        // agents and admins manage the catalog
                        .requestMatchers("/offers/**", "/destinations/**", "/transportations/**")
                        .hasAnyRole("AGENT", "ADMIN")
                        .anyRequest().authenticated())
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter()))
                        .authenticationEntryPoint((req, res, ex) ->
                                writeError(HttpStatus.UNAUTHORIZED, "A valid token is required", req, res))
                        .accessDeniedHandler((req, res, ex) ->
                                writeError(HttpStatus.FORBIDDEN, "Your role does not allow this action", req, res)))
                .build();
    }

    /** Keycloak roles are in realm_access.roles: CLIENT becomes ROLE_CLIENT. */
    private static JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(SecurityConfig::realmRoles);
        return converter;
    }

    private static Collection<GrantedAuthority> realmRoles(Jwt jwt) {
        Map<String, Object> realmAccess = jwt.getClaimAsMap("realm_access");
        if (realmAccess == null || !(realmAccess.get("roles") instanceof Collection<?> roles)) {
            return List.of();
        }
        return roles.stream().<GrantedAuthority>map(role -> new SimpleGrantedAuthority("ROLE_" + role)).toList();
    }

    private void writeError(HttpStatus status, String message, HttpServletRequest req, HttpServletResponse res)
            throws IOException {
        res.setStatus(status.value());
        res.setContentType(MediaType.APPLICATION_JSON_VALUE);
        res.setCharacterEncoding("UTF-8");
        res.getWriter().write(objectMapper.writeValueAsString(new ApiError(
                Instant.now(), status.value(), status.getReasonPhrase(), message, req.getRequestURI())));
    }
}
