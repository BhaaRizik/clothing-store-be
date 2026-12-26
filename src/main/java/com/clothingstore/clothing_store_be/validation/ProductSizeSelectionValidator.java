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
public class ProductSizeSelectionValidator implements ConstraintValidator<ProductSizeSelection, List<String>> {

    private final CatalogFilterProperties catalogFilterProperties;

    @Override
    public boolean isValid(List<String> sizes, ConstraintValidatorContext context) {
        int configuredMaxCount = catalogFilterProperties.maxSelectedValues();
        boolean wellFormed = Optional.ofNullable(sizes)
                .map(selectedSizes -> selectedSizes.size() <= configuredMaxCount
                        && selectedSizes.stream().allMatch(this::isWellFormedSize))
                .orElse(true);
        if (!wellFormed) {
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate(
                            ValidationConstants.SIZE_SELECTION_MESSAGE_FORMAT.formatted(configuredMaxCount))
                    .addConstraintViolation();
        }
        return wellFormed;
    }

    private boolean isWellFormedSize(String size) {
        return Objects.nonNull(size) && !size.isBlank() && size.length() <= ValidationConstants.MAX_SIZE_FILTER_LENGTH;
    }
}
