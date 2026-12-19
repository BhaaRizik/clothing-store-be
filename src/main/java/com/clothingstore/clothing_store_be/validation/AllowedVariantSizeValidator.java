package com.clothingstore.clothing_store_be.validation;

import com.clothingstore.clothing_store_be.config.CatalogVariantProperties;
import com.clothingstore.clothing_store_be.constants.ValidationConstants;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import lombok.RequiredArgsConstructor;

import java.util.Optional;

@RequiredArgsConstructor
public class AllowedVariantSizeValidator implements ConstraintValidator<AllowedVariantSize, String> {

    private final CatalogVariantProperties catalogVariantProperties;

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        boolean allowed = Optional.ofNullable(value)
                .map(catalogVariantProperties.allowedSizes()::contains)
                .orElse(true);
        if (!allowed) {
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate(ValidationConstants.VARIANT_SIZE_MESSAGE_FORMAT.formatted(
                            String.join(ValidationConstants.LANGUAGE_SEPARATOR, catalogVariantProperties.allowedSizes())))
                    .addConstraintViolation();
        }
        return allowed;
    }
}
