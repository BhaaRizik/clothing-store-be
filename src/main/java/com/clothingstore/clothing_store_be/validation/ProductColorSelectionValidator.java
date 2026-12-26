package com.clothingstore.clothing_store_be.validation;

import com.clothingstore.clothing_store_be.config.CatalogFilterProperties;
import com.clothingstore.clothing_store_be.constants.ValidationConstants;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

@RequiredArgsConstructor
public class ProductColorSelectionValidator implements ConstraintValidator<ProductColorSelection, List<String>> {

    private final CatalogFilterProperties catalogFilterProperties;

    @Override
    public boolean isValid(List<String> colors, ConstraintValidatorContext context) {
        int configuredMaxCount = catalogFilterProperties.maxSelectedValues();
        boolean wellFormed = Optional.ofNullable(colors)
                .map(selectedColors -> selectedColors.size() <= configuredMaxCount
                        && selectedColors.stream().allMatch(this::isWellFormedColorCode))
                .orElse(true);
        if (!wellFormed) {
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate(
                            ValidationConstants.COLOR_SELECTION_MESSAGE_FORMAT.formatted(configuredMaxCount))
                    .addConstraintViolation();
        }
        return wellFormed;
    }

    private boolean isWellFormedColorCode(String colorCode) {
        return Objects.nonNull(colorCode)
                && colorCode.length() <= ValidationConstants.MAX_COLOR_FILTER_LENGTH
                && ValidationConstants.COLOR_CODE_PATTERN.matcher(colorCode).matches();
    }
}
