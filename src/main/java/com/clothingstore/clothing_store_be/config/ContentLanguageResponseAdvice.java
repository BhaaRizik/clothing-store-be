package com.clothingstore.clothing_store_be.config;

import com.clothingstore.clothing_store_be.ClothingStoreBeApplication;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

import java.util.Optional;
import java.util.function.Predicate;

@ControllerAdvice(basePackageClasses = ClothingStoreBeApplication.class)
public class ContentLanguageResponseAdvice implements ResponseBodyAdvice<Object> {

    @Override
    public boolean supports(MethodParameter returnType, Class<? extends HttpMessageConverter<?>> converterType) {
        return true;
    }

    @Override
    public Object beforeBodyWrite(Object body, MethodParameter returnType, MediaType selectedContentType,
            Class<? extends HttpMessageConverter<?>> selectedConverterType, ServerHttpRequest request,
            ServerHttpResponse response) {
        HttpHeaders responseHeaders = response.getHeaders();
        responseHeaders.add(HttpHeaders.VARY, HttpHeaders.ACCEPT_LANGUAGE);
        Optional.ofNullable(body)
                .filter(Predicate.not(ProblemDetail.class::isInstance))
                .ifPresent(localizedBody -> responseHeaders.set(HttpHeaders.CONTENT_LANGUAGE,
                        LocaleContextHolder.getLocale().toLanguageTag()));
        return body;
    }
}
