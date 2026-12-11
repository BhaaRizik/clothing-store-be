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
                                + "POST /api/v1/auth/admin/login. Endpoints under /api/v1/account require a customer "
                                + "bearer token from POST /api/v1/auth/customer/register or "
                                + "POST /api/v1/auth/customer/login; the same token may be sent to "
                                + "POST /api/v1/checkout/payments to link the order to the customer."))
                .components(new Components().addSecuritySchemes(SecurityConstants.BEARER_SECURITY_SCHEME,
                        new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme(SecurityConstants.BEARER_SCHEME)
                                .bearerFormat(SecurityConstants.JWT_TYPE)));
    }
}
