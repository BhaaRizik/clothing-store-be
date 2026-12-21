package com.clothingstore.clothing_store_be.validation;

import com.clothingstore.clothing_store_be.config.CatalogVariantProperties;
import jakarta.validation.ConstraintValidatorContext;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class MaxStockQuantityValidatorTest {

    private final MaxStockQuantityValidator maxStockQuantityValidator =
            new MaxStockQuantityValidator(new CatalogVariantProperties(List.of("M"), 64, 1000000));

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 999999, 1000000})
    void stockUpToTheConfiguredMaximumIsValid(int stockQuantity) {
        assertThat(maxStockQuantityValidator.isValid(stockQuantity, mock(ConstraintValidatorContext.class))).isTrue();
    }

    @Test
    void missingStockIsLeftToNotNull() {
        assertThat(maxStockQuantityValidator.isValid(null, mock(ConstraintValidatorContext.class))).isTrue();
    }

    @ParameterizedTest
    @ValueSource(ints = {1000001, Integer.MAX_VALUE})
    void stockAboveTheConfiguredMaximumIsRejectedWithTheLimitInTheMessage(int stockQuantity) {
        ConstraintValidatorContext context = mock(ConstraintValidatorContext.class, RETURNS_DEEP_STUBS);

        assertThat(maxStockQuantityValidator.isValid(stockQuantity, context)).isFalse();
        verify(context).buildConstraintViolationWithTemplate("must be at most 1000000");
        verify(context).disableDefaultConstraintViolation();
    }
}
