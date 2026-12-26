package com.clothingstore.clothing_store_be.validation;

import com.clothingstore.clothing_store_be.config.CatalogVariantProperties;
import com.clothingstore.clothing_store_be.constants.ValidationConstants;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import lombok.RequiredArgsConstructor;

import java.util.Optional;

@RequiredArgsConstructor
public class CatalogSkuValidator implements ConstraintValidator<CatalogSku, String> {

    private final CatalogVariantProperties catalogVariantProperties;

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        int configuredMaxLength = catalogVariantProperties.maxSkuLength();
        boolean wellFormed = Optional.ofNullable(value)
                .map(sku -> sku.length() <= configuredMaxLength && ValidationConstants.SKU_PATTERN.matcher(sku).matches())
                .orElse(true);
        if (!wellFormed) {
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate(ValidationConstants.SKU_MESSAGE_FORMAT.formatted(configuredMaxLength))
                    .addConstraintViolation();
        }
        return wellFormed;
    }
}
