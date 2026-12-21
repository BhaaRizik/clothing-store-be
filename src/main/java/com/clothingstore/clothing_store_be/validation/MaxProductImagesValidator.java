package com.clothingstore.clothing_store_be.validation;

import com.clothingstore.clothing_store_be.config.CatalogContentProperties;
import com.clothingstore.clothing_store_be.constants.ValidationConstants;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.Optional;

@RequiredArgsConstructor
public class MaxProductImagesValidator implements ConstraintValidator<MaxProductImages, List<?>> {

    private final CatalogContentProperties catalogContentProperties;

    @Override
    public boolean isValid(List<?> value, ConstraintValidatorContext context) {
        int configuredMaximum = catalogContentProperties.maxImagesPerProduct();
        boolean withinLimit = Optional.ofNullable(value).map(images -> images.size() <= configuredMaximum).orElse(true);
        if (!withinLimit) {
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate(
                            ValidationConstants.MAX_IMAGES_MESSAGE_FORMAT.formatted(configuredMaximum))
                    .addConstraintViolation();
        }
        return withinLimit;
    }
}
