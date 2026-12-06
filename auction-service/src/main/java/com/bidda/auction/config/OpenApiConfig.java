package com.bidda.auction.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;

@Configuration
public class OpenApiConfig {

    private static final String BEARER = "bearer-jwt";

    @Bean
    OpenAPI biddaOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Bidda API")
                        .version("v1")
                        .description("Online auctions for India: accounts, listings with photos, full-text search, "
                                + "concurrency-safe bidding and live updates. Log in with POST /api/v1/auth/login, "
                                + "then click Authorize and paste the accessToken."))
                .components(new Components().addSecuritySchemes(BEARER, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER));
    }
}
