package com.clothingstore.clothing_store_be.config;

import com.clothingstore.clothing_store_be.constants.SecurityConstants;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    OpenAPI clothingStoreOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Clothing Store API")
                        .version("v1")
                        .description("Storefront catalog, guest cart and administrator API. Storefront and cart "
                                + "endpoints are public; cart endpoints identify the cart by the X-Cart-Id header. "
                                + "Endpoints under /api/v1/admin require an administrator bearer token from "
                                + "POST /api/v1/auth/admin/login."))
                .components(new Components().addSecuritySchemes(SecurityConstants.BEARER_SECURITY_SCHEME,
                        new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme(SecurityConstants.BEARER_SCHEME)
                                .bearerFormat(SecurityConstants.JWT_TYPE)));
    }
}
