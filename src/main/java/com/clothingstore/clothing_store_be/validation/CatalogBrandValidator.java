package com.clothingstore.clothing_store_be.validation;

import com.clothingstore.clothing_store_be.config.CatalogContentProperties;
import com.clothingstore.clothing_store_be.constants.ValidationConstants;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import lombok.RequiredArgsConstructor;

import java.util.Optional;

@RequiredArgsConstructor
public class CatalogBrandValidator implements ConstraintValidator<CatalogBrand, String> {

    private final CatalogContentProperties catalogContentProperties;

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        int configuredMaxLength = catalogContentProperties.maxBrandLength();
        boolean wellFormed = Optional.ofNullable(value)
                .map(brand -> !brand.isBlank() && brand.length() <= configuredMaxLength)
                .orElse(true);
        if (!wellFormed) {
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate(
                            ValidationConstants.BRAND_MESSAGE_FORMAT.formatted(configuredMaxLength))
                    .addConstraintViolation();
        }
        return wellFormed;
    }
}
