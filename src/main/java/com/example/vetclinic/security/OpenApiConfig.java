package com.example.vetclinic.security;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

/**
 * Tells Swagger UI that the API uses HTTP Basic. Swagger then shows an Authorize
 * button: log in once with one of the sample employees (for example
 * surgeon@pawcare.example / surgeon123) and every "Try it out" call is sent as
 * that role. Open it at http://localhost:8080/swagger-ui.html
 */
@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "VetClinic API",
                version = "1.0",
                description = "Veterinary clinic franchise management. Click Authorize and log in "
                        + "as one of the sample employees to try the endpoints with that role."),
        security = @SecurityRequirement(name = "basicAuth"))
@SecurityScheme(name = "basicAuth", type = SecuritySchemeType.HTTP, scheme = "basic")
public class OpenApiConfig {
}
