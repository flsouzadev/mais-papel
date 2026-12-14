package br.com.maispapel.api.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Metadados do OpenAPI e esquema de segurança Bearer JWT para o Swagger UI.
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI maisPapelOpenApi() {
        SecurityScheme bearerAuth = new SecurityScheme()
                .name("bearerAuth")
                .type(SecurityScheme.Type.HTTP)
                .scheme("bearer")
                .bearerFormat("JWT");

        return new OpenAPI()
                .info(new Info()
                        .title("Mais Papel API")
                        .version("v1")
                        .description("API de controle de vendas e envios da papelaria Mais Papel"))
                .components(new Components().addSecuritySchemes("bearerAuth", bearerAuth));
    }
}
