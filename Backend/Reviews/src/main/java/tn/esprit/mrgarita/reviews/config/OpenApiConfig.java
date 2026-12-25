package tn.esprit.mrgarita.reviews.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Swagger UI: http://localhost:8085/swagger-ui.html. "Authorize" takes the Keycloak access_token. */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI reviewsOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Margarita Agency - Reviews API")
                        .version("1.0")
                        .description("Ratings and comments on offers, translation (en, fr, ar), "
                                + "replies by the Gemini agent and moderation."))
                .components(new Components().addSecuritySchemes("keycloak", new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("keycloak"));
    }
}
