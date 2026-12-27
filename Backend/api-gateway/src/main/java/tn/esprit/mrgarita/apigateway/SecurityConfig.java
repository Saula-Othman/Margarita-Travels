package tn.esprit.mrgarita.apigateway;

import java.util.Collection;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverterAdapter;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.CorsConfigurationSource;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;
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
                .cors(Customizer.withDefaults())
                .authorizeExchange(exchange -> exchange
                        .pathMatchers(HttpMethod.OPTIONS).permitAll()
                        .pathMatchers("/actuator/**").permitAll()
                        // public: browse the catalog
                        .pathMatchers(HttpMethod.GET, "/cataloge/offers/**", "/cataloge/destinations/**",
                                "/cataloge/transportations/**").permitAll()
                        .pathMatchers(HttpMethod.GET, "/reviews/offers/**").permitAll()
                        // agents and admins manage offers
                        .pathMatchers(HttpMethod.POST, "/cataloge/**").hasAnyRole("AGENT", "ADMIN")
                        .pathMatchers(HttpMethod.PUT, "/cataloge/**").hasAnyRole("AGENT", "ADMIN")
                        .pathMatchers(HttpMethod.DELETE, "/cataloge/**").hasAnyRole("AGENT", "ADMIN")
                        // seats: only Booking changes them, from service to service and not through the gateway
                        .pathMatchers(HttpMethod.PATCH, "/cataloge/**").denyAll()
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

    /** The Angular app is on another port, so the browser asks if it can call the gateway. */
    @Bean
    public CorsConfigurationSource corsConfigurationSource(
            @Value("${margarita.frontend-url:http://localhost:4200}") String frontendUrl) {
        CorsConfiguration cors = new CorsConfiguration();
        cors.setAllowedOrigins(List.of(frontendUrl));
        cors.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE"));
        cors.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        cors.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", cors);
        return source;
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
