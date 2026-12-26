package com.clothingstore.clothing_store_be.validation;

import com.clothingstore.clothing_store_be.config.CatalogContentProperties;
import com.clothingstore.clothing_store_be.constants.ValidationConstants;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import lombok.RequiredArgsConstructor;

import java.util.Optional;

@RequiredArgsConstructor
public class CatalogImageUrlValidator implements ConstraintValidator<CatalogImageUrl, String> {

    private final CatalogContentProperties catalogContentProperties;

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        int configuredMaxLength = catalogContentProperties.maxImageUrlLength();
        boolean wellFormed = Optional.ofNullable(value)
                .map(url -> url.length() <= configuredMaxLength
                        && ValidationConstants.IMAGE_URL_PATTERN.matcher(url).matches())
                .orElse(true);
        if (!wellFormed) {
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate(
                            ValidationConstants.IMAGE_URL_MESSAGE_FORMAT.formatted(configuredMaxLength))
                    .addConstraintViolation();
        }
        return wellFormed;
    }
}
