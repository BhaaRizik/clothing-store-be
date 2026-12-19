package com.clothingstore.clothing_store_be.validation;

import com.clothingstore.clothing_store_be.config.CatalogContentProperties;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.ConstraintValidatorContext.ConstraintViolationBuilder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CatalogImageUrlValidatorTest {

    private final CatalogImageUrlValidator catalogImageUrlValidator =
            new CatalogImageUrlValidator(new CatalogContentProperties(200, 5000, 60, 100, 300, 20));

    private ConstraintValidatorContext context;
    private ConstraintViolationBuilder violationBuilder;

    @BeforeEach
    void createContext() {
        context = mock(ConstraintValidatorContext.class);
        violationBuilder = mock(ConstraintViolationBuilder.class);
        when(context.buildConstraintViolationWithTemplate(anyString())).thenReturn(violationBuilder);
    }

    @Test
    void nullIsValidBecauseTheImageIsOptional() {
        assertThat(catalogImageUrlValidator.isValid(null, context)).isTrue();
        verify(context, never()).buildConstraintViolationWithTemplate(anyString());
    }

    @ParameterizedTest
    @ValueSource(strings = {"https://cdn.example.com/a.jpg", "https://cdn.example.com:8443/img/a.png?w=400",
            "https://example.com", "/images/catalog/category-men.svg", "/images/a_b-c~1.webp"})
    void acceptsHttpsUrlsAndPathsUnderImages(String url) {
        assertThat(catalogImageUrlValidator.isValid(url, context)).isTrue();
    }

    @ParameterizedTest
    @EmptySource
    @ValueSource(strings = {"http://cdn.example.com/a.jpg", "javascript:alert(1)", "data:image/png;base64,AAAA",
            "//cdn.example.com/a.jpg", "/static/a.jpg", "/images/../secret", "/images/", "images/a.jpg",
            "HTTPS://cdn.example.com/a.jpg", "https://cdn.example.com/a b.jpg", "https://cdn.example.com/\"onerror",
            "https:///a.jpg", "ftp://cdn.example.com/a.jpg", "/images/a.jpg\n",
            "https://cdn.example.com/a-very-long-path-that-exceeds-the-limit.jpg"})
    void rejectsOtherSchemesRelativePathsAndOverlongUrlsWithConfiguredMaximumInMessage(String url) {
        assertThat(catalogImageUrlValidator.isValid(url, context)).isFalse();
        verify(context).disableDefaultConstraintViolation();
        verify(context).buildConstraintViolationWithTemplate(
                "must be an https:// URL or a path under /images/ of at most 60 characters");
        verify(violationBuilder).addConstraintViolation();
    }
}
