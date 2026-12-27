package tn.esprit.mrgarita.loyaltypromotions.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Swagger page: http://localhost:8087/swagger-ui.html. "Authorize" takes a Keycloak access token. */
@Configuration
public class OpenApiConfig {

    private static final String BEARER = "keycloak";

    @Bean
    public OpenAPI loyaltyOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Margarita Agency - Loyalty and Promotions API")
                        .version("1.0")
                        .description("Loyalty points and promo codes"))
                .components(new Components().addSecuritySchemes(BEARER, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER));
    }
}
