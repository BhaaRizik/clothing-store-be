package com.clothingstore.clothing_store_be.config;

import com.clothingstore.clothing_store_be.constants.CartConstants;
import com.clothingstore.clothing_store_be.constants.CheckoutConstants;
import com.clothingstore.clothing_store_be.constants.OrderConstants;
import com.clothingstore.clothing_store_be.constants.PaymentConstants;
import com.clothingstore.clothing_store_be.constants.SecurityConstants;
import com.clothingstore.clothing_store_be.exception.common.ProblemDetailFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.web.servlet.DispatcherServlet;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import tools.jackson.databind.cfg.CoercionAction;
import tools.jackson.databind.cfg.CoercionInputShape;
import tools.jackson.databind.type.LogicalType;

@Configuration
@RequiredArgsConstructor
@Import(ProblemDetailFactory.class)
@EnableConfigurationProperties({CorsProperties.class, CatalogPaginationProperties.class, CatalogSlugProperties.class,
        CartProperties.class, ErrorProperties.class, I18nProperties.class, CheckoutProperties.class,
        AdminOrderPaginationProperties.class,
        AccountOrderPaginationProperties.class, CatalogSearchProperties.class, CatalogFilterProperties.class,
        CatalogContentProperties.class, AdminProductPaginationProperties.class, CatalogVariantProperties.class})
public class WebConfig implements WebMvcConfigurer {

    private final CorsProperties corsProperties;
    private final I18nProperties i18nProperties;

    @Bean(DispatcherServlet.LOCALE_RESOLVER_BEAN_NAME)
    LocaleResolver localeResolver() {
        return new AcceptLanguageLocaleResolver(i18nProperties);
    }

    @Bean
    JsonMapperBuilderCustomizer strictIntegerInputCustomizer() {
        return builder -> builder.withCoercionConfig(LogicalType.Integer, coercionConfig -> coercionConfig
                .setCoercion(CoercionInputShape.Float, CoercionAction.Fail)
                .setCoercion(CoercionInputShape.String, CoercionAction.Fail)
                .setCoercion(CoercionInputShape.EmptyString, CoercionAction.Fail)
                .setCoercion(CoercionInputShape.Boolean, CoercionAction.Fail));
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        String[] allowedOrigins = corsProperties.allowedOrigins().toArray(String[]::new);
        String[] allowedHeaders = {HttpHeaders.CONTENT_TYPE, HttpHeaders.ACCEPT, HttpHeaders.ACCEPT_LANGUAGE,
                CartConstants.CART_ID_HEADER};
        String[] loginAllowedHeaders = {HttpHeaders.CONTENT_TYPE, HttpHeaders.ACCEPT, HttpHeaders.ACCEPT_LANGUAGE};
        String[] adminAllowedHeaders = {HttpHeaders.CONTENT_TYPE, HttpHeaders.ACCEPT, HttpHeaders.ACCEPT_LANGUAGE,
                HttpHeaders.AUTHORIZATION};
        registry.addMapping(SecurityConstants.AUTH_PATH_PATTERN)
                .allowedOrigins(allowedOrigins)
                .allowedMethods("POST", "OPTIONS")
                .allowedHeaders(loginAllowedHeaders)
                .allowCredentials(false)
                .maxAge(3600);
        registry.addMapping(SecurityConstants.ADMIN_PATH_PATTERN)
                .allowedOrigins(allowedOrigins)
                .allowedMethods("GET", "HEAD", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
                .allowedHeaders(adminAllowedHeaders)
                .allowCredentials(false)
                .maxAge(3600);
        registry.addMapping(SecurityConstants.ACCOUNT_PATH_PATTERN)
                .allowedOrigins(allowedOrigins)
                .allowedMethods("GET", "HEAD", "OPTIONS")
                .allowedHeaders(adminAllowedHeaders)
                .allowCredentials(false)
                .maxAge(3600);
        registry.addMapping(CartConstants.CART_CORS_PATH_PATTERN)
                .allowedOrigins(allowedOrigins)
                .allowedMethods("GET", "HEAD", "POST", "PATCH", "DELETE", "OPTIONS")
                .allowedHeaders(allowedHeaders)
                .allowCredentials(false)
                .maxAge(3600);
        String[] checkoutAllowedHeaders = {HttpHeaders.CONTENT_TYPE, HttpHeaders.ACCEPT, HttpHeaders.ACCEPT_LANGUAGE,
                CartConstants.CART_ID_HEADER, CheckoutConstants.CHECKOUT_TOKEN_HEADER, HttpHeaders.AUTHORIZATION};
        String[] orderAllowedHeaders = {HttpHeaders.CONTENT_TYPE, HttpHeaders.ACCEPT, HttpHeaders.ACCEPT_LANGUAGE,
                OrderConstants.ORDER_TOKEN_HEADER};
        registry.addMapping(CheckoutConstants.CHECKOUT_CORS_PATH_PATTERN)
                .allowedOrigins(allowedOrigins)
                .allowedMethods("GET", "HEAD", "POST", "OPTIONS")
                .allowedHeaders(checkoutAllowedHeaders)
                .exposedHeaders(HttpHeaders.LOCATION)
                .allowCredentials(false)
                .maxAge(3600);
        registry.addMapping(OrderConstants.ORDERS_CORS_PATH_PATTERN)
                .allowedOrigins(allowedOrigins)
                .allowedMethods("GET", "HEAD", "OPTIONS")
                .allowedHeaders(orderAllowedHeaders)
                .allowCredentials(false)
                .maxAge(3600);
        registry.addMapping(PaymentConstants.MOCK_PAYMENTS_CORS_PATH_PATTERN)
                .allowedOrigins(allowedOrigins)
                .allowedMethods("GET", "HEAD", "POST", "OPTIONS")
                .allowedHeaders(loginAllowedHeaders)
                .allowCredentials(false)
                .maxAge(3600);
        registry.addMapping("/api/**")
                .allowedOrigins(allowedOrigins)
                .allowedMethods("GET", "HEAD", "OPTIONS")
                .allowedHeaders(allowedHeaders)
                .allowCredentials(false)
                .maxAge(3600);
    }
}
