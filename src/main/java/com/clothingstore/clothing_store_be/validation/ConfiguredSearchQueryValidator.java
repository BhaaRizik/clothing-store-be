package com.clothingstore.clothing_store_be.validation;

import com.clothingstore.clothing_store_be.config.CatalogSearchProperties;
import com.clothingstore.clothing_store_be.constants.ValidationConstants;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import lombok.RequiredArgsConstructor;

import java.util.Optional;

@RequiredArgsConstructor
public class ConfiguredSearchQueryValidator implements ConstraintValidator<ConfiguredSearchQuery, String> {

    private final CatalogSearchProperties catalogSearchProperties;

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        int configuredMaxLength = catalogSearchProperties.maxQueryLength();
        boolean withinLimit = Optional.ofNullable(value)
                .map(String::strip)
                .map(searchTerm -> searchTerm.length() <= configuredMaxLength)
                .orElse(true);
        if (!withinLimit) {
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate(
                            ValidationConstants.SEARCH_QUERY_MESSAGE_FORMAT.formatted(configuredMaxLength))
                    .addConstraintViolation();
        }
        return withinLimit;
    }
}
