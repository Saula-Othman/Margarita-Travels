package tn.esprit.mrgarita.apigateway;

import java.util.Collection;
import java.util.List;
import java.util.Map;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverterAdapter;
import org.springframework.security.web.server.SecurityWebFilterChain;
import reactor.core.publisher.Mono;

/**
 * The gateway validates the Keycloak JWT and applies rules by role.
 * Roles come from the token claim realm_access.roles (CLIENT, AGENT, ADMIN).
 * Paths use the service id in lowercase, for example /cataloge/offers.
 */
@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {
        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .authorizeExchange(exchange -> exchange
                        .pathMatchers(HttpMethod.OPTIONS).permitAll()
                        .pathMatchers("/actuator/**").permitAll()
                        // public: browse offers
                        .pathMatchers(HttpMethod.GET, "/cataloge/offers/**").permitAll()
                        .pathMatchers(HttpMethod.GET, "/reviews/offers/**").permitAll()
                        // agents and admins manage offers
                        .pathMatchers(HttpMethod.POST, "/cataloge/**").hasAnyRole("AGENT", "ADMIN")
                        .pathMatchers(HttpMethod.PUT, "/cataloge/**").hasAnyRole("AGENT", "ADMIN")
                        .pathMatchers(HttpMethod.DELETE, "/cataloge/**").hasAnyRole("AGENT", "ADMIN")
                        // users: everyone sees their own profile, agents read one user, admins list them
                        .pathMatchers("/user/users/me").authenticated()
                        .pathMatchers(HttpMethod.GET, "/user/users").hasRole("ADMIN")
                        .pathMatchers(HttpMethod.GET, "/user/users/*").hasAnyRole("AGENT", "ADMIN")
                        // admins create promo codes
                        .pathMatchers(HttpMethod.POST, "/loyalty-promotions/promos").hasRole("ADMIN")
                        // everything else needs a valid token
                        .anyExchange().authenticated())
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(keycloakRoleConverter())))
                .build();
    }

    private Converter<Jwt, Mono<AbstractAuthenticationToken>> keycloakRoleConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            Map<String, Object> realmAccess = jwt.getClaim("realm_access");
            if (realmAccess == null || !(realmAccess.get("roles") instanceof Collection<?> roles)) {
                return List.<GrantedAuthority>of();
            }
            return roles.stream()
                    .<GrantedAuthority>map(role -> new SimpleGrantedAuthority("ROLE_" + role))
                    .toList();
        });
        return new ReactiveJwtAuthenticationConverterAdapter(converter);
    }
}
