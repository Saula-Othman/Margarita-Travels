package tn.esprit.mrgarita.margeritacataloge.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    /** Adds the "Authorize" button: paste the Keycloak access_token there. */
    @Bean
    public OpenAPI catalogeOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Margarita Agency - Cataloge API")
                        .version("1.0")
                        .description("Destinations, offers and transport. Reading is public. Changes need the token of an agent or an admin."))
                .components(new Components().addSecuritySchemes("keycloak", new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("keycloak"));
    }
}
