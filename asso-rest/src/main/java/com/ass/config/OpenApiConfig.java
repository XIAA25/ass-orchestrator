package com.ass.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// Swagger UI: /swagger, OpenAPI document: /api-docs.
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI openApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("ass-orchestrator API")
                        .version("v1")
                        .description("Backend of the Arcade Scheduling System. Authentication uses HttpOnly cookies: "
                                + "call POST /api/authentication/login (or register) from this page, and the "
                                + "following calls from this page are authenticated automatically.")
                        .license(new License().name("MIT").url("https://opensource.org/license/mit")));
    }
}
