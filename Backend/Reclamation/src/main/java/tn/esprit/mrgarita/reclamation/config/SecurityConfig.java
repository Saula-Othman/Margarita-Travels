package tn.esprit.mrgarita.reclamation.config;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.oauth2.server.resource.web.access.BearerTokenAccessDeniedHandler;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import tn.esprit.mrgarita.reclamation.exception.ReclamationErrorHandler.ApiError;
import tools.jackson.databind.json.JsonMapper;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {
    private static final Set<String> ROLES = Set.of("CLIENT", "AGENT", "ADMIN");

    @Bean
    SecurityFilterChain reclamationSecurity(HttpSecurity http, JsonMapper json) throws Exception {
        var converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(SecurityConfig::realmAuthorities);
        var bearerLogin = new BearerTokenAuthenticationEntryPoint();
        var bearerRefus = new BearerTokenAccessDeniedHandler();

        return http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(access -> access
                        .requestMatchers("/actuator/health", "/actuator/health/**",
                                "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs", "/v3/api-docs/**")
                        .permitAll()
                        .anyRequest().hasAnyRole("CLIENT", "AGENT", "ADMIN"))
                .oauth2ResourceServer(resourceServer -> resourceServer
                        .authenticationEntryPoint((request, response, failure) -> {
                            bearerLogin.commence(request, response, failure);
                            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                            var status = HttpStatus.valueOf(response.getStatus());
                            json.writeValue(response.getOutputStream(),
                                    ApiError.creer(status, "Authentification Bearer requise ou invalide.", request));
                        })
                        .accessDeniedHandler((request, response, failure) -> {
                            bearerRefus.handle(request, response, failure);
                            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                            json.writeValue(response.getOutputStream(),
                                    ApiError.creer(HttpStatus.FORBIDDEN, "Accès interdit.", request));
                        })
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(converter)))
                .build();
    }

    static Collection<GrantedAuthority> realmAuthorities(Jwt jwt) {
        Object claim = jwt.getClaim("realm_access");
        if (!(claim instanceof Map<?, ?> realm) || !(realm.get("roles") instanceof Collection<?> roles)) {
            return List.of();
        }
        return roles.stream()
                .filter(String.class::isInstance)
                .map(String.class::cast)
                .filter(ROLES::contains)
                .distinct()
                .<GrantedAuthority>map(role -> new SimpleGrantedAuthority("ROLE_" + role))
                .toList();
    }
}
