package com.clothingstore.clothing_store_be.validation;

import com.clothingstore.clothing_store_be.config.CatalogVariantProperties;
import com.clothingstore.clothing_store_be.constants.ValidationConstants;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import lombok.RequiredArgsConstructor;

import java.util.Optional;

@RequiredArgsConstructor
public class MaxStockQuantityValidator implements ConstraintValidator<MaxStockQuantity, Integer> {

    private final CatalogVariantProperties catalogVariantProperties;

    @Override
    public boolean isValid(Integer value, ConstraintValidatorContext context) {
        int configuredMaxStockQuantity = catalogVariantProperties.maxStockQuantity();
        boolean withinLimit = Optional.ofNullable(value)
                .map(stockQuantity -> stockQuantity <= configuredMaxStockQuantity)
                .orElse(true);
        if (!withinLimit) {
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate(
                            ValidationConstants.MAX_STOCK_QUANTITY_MESSAGE_FORMAT.formatted(configuredMaxStockQuantity))
                    .addConstraintViolation();
        }
        return withinLimit;
    }
}
